# Báo cáo thiết kế kiến trúc - Module Voucher Flash Sale

## 1. Vấn đề cần giải quyết

Chiến dịch "Flash Sale Giờ Vàng" phát hành mã giảm giá số lượng rất ít, ví dụ `IPHONE_1K` chỉ có 10 lượt sử dụng. Khi nhiều người dùng cùng bấm "Áp dụng mã" tại cùng một thời điểm, hệ thống cũ có thể cho nhiều request cùng đọc thấy voucher vẫn còn lượt, sau đó cùng ghi thành công. Đây là lỗi race condition.

Yêu cầu nghiệp vụ:

- Không được dùng quá tổng số lượt của voucher.
- Một người dùng chỉ được dùng một voucher một lần.
- Voucher `INACTIVE`, chưa tới thời gian sử dụng hoặc đã hết hạn phải bị từ chối.
- Khi có tranh chấp dữ liệu, hệ thống không trả lỗi 500 mà hiển thị thông báo thân thiện ở trang giỏ hàng.

## 2. Thiết kế CSDL

### ERD

```mermaid
erDiagram
    USERS ||--o{ USER_VOUCHERS : uses
    VOUCHERS ||--o{ USER_VOUCHERS : recorded_by

    USERS {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
    }

    VOUCHERS {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
        DOUBLE discount_amount
        INT total_quantity
        INT used_quantity
        VARCHAR status
        DATETIME start_at
        DATETIME end_at
    }

    USER_VOUCHERS {
        BIGINT id PK
        BIGINT user_id FK
        BIGINT voucher_id FK
        DATETIME used_at
    }
```

### Các bảng

| Bảng | Vai trò |
|---|---|
| `users` | Lưu thông tin người dùng áp mã |
| `vouchers` | Lưu mã voucher, số lượng tổng, số lượng đã dùng, trạng thái, hạn sử dụng |
| `user_vouchers` | Lưu lịch sử người dùng đã áp voucher nào |

### Ràng buộc quan trọng

| Ràng buộc | Mục đích |
|---|---|
| `vouchers.code` unique | Không cho trùng mã voucher |
| `users.email` unique | Không cho trùng email người dùng |
| Unique `(user_id, voucher_id)` trong `user_vouchers` | Chặn một user dùng lại cùng một voucher |
| `@ManyToOne` từ `UserVoucher` tới `User` và `Voucher` | Lưu lịch sử sử dụng mã |
| `@OneToMany` từ `User`, `Voucher` tới `UserVoucher` | Thể hiện quan hệ một-nhiều |

## 3. Vì sao xảy ra race condition

Khi voucher chỉ còn 1 lượt và có 10 request cùng chạy:

1. Cả 10 request cùng đọc `used_quantity = 9`, `total_quantity = 10`.
2. Cả 10 request đều thấy `used_quantity < total_quantity`, nên nghĩ voucher còn lượt.
3. Cả 10 request cùng tăng `used_quantity` và lưu lịch sử.
4. Kết quả có thể có nhiều hơn 1 người dùng áp thành công, vượt quá số lượng thật.

Lỗi này xảy ra vì thao tác kiểm tra "còn lượt không" và thao tác ghi "tăng số lượt đã dùng" không được bảo vệ trong môi trường nhiều request đồng thời.

## 4. Chiến lược xử lý concurrency

Có 2 hướng phổ biến trong Spring Data JPA:

| Chiến lược | Cách làm | Ưu điểm | Nhược điểm |
|---|---|---|---|
| Optimistic Locking | Thêm `@Version` vào entity. Nếu 2 transaction cùng sửa 1 bản ghi, transaction commit sau sẽ bị lỗi version | Phù hợp hệ thống ít va chạm, không giữ lock lâu | Với Flash Sale rất nhiều va chạm, nhiều request sẽ thất bại và phải retry |
| Pessimistic Locking | Dùng `@Lock(LockModeType.PESSIMISTIC_WRITE)` để khóa dòng voucher khi đọc | Phù hợp voucher số lượng rất ít, cần đảm bảo tuyệt đối không vượt lượt | Request sau phải chờ request trước commit |

### Lựa chọn

Chọn `PESSIMISTIC_WRITE`.

Lý do:

- Bài toán có số lượng voucher cực ít và lượng request cùng lúc rất cao.
- Cần đảm bảo chỉ một transaction được kiểm tra và cập nhật một voucher tại một thời điểm.
- Khi request đầu tiên khóa dòng voucher `IPHONE_1K`, các request khác phải chờ. Sau khi request đầu commit, request kế tiếp đọc dữ liệu mới nhất rồi kiểm tra lại số lượt còn lại.

Code áp dụng trong Repository:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT v FROM Voucher v WHERE v.code = :code")
Optional<Voucher> findByCodeForUpdate(@Param("code") String code);
```

Service được đặt `@Transactional`, nên lock giữ từ lúc đọc voucher tới khi cập nhật `used_quantity` và lưu `user_vouchers` xong.

## 5. Luồng xử lý nghiệp vụ

1. Controller nhận `userId` và `voucherCode` từ form.
2. Controller gọi `voucherService.applyVoucher(userId, voucherCode)` trong `try-catch`.
3. Service mở transaction.
4. Service tìm user.
5. Service tìm voucher bằng `findByCodeForUpdate`, lúc này DB khóa dòng voucher.
6. Service kiểm tra:
   - Voucher tồn tại không.
   - Voucher có `ACTIVE` không.
   - Voucher còn hạn không.
   - User đã dùng voucher này chưa.
   - Voucher còn lượt không.
7. Nếu hợp lệ:
   - Tăng `used_quantity`.
   - Thêm bản ghi vào `user_vouchers`.
8. Nếu lỗi nghiệp vụ hoặc lỗi tranh chấp dữ liệu, Controller bắt exception và trả về lại `cart.html` với thông báo rõ ràng.

## 6. Các file chính đã triển khai

| Nhóm | File |
|---|---|
| Entity | `model/User.java`, `model/Voucher.java`, `model/UserVoucher.java`, `model/VoucherStatus.java` |
| Repository | `repository/IUserRepository.java`, `repository/IVoucherRepository.java`, `repository/IUserVoucherRepository.java` |
| Service | `service/IVoucherService.java`, `service/impl/VoucherServiceImpl.java` |
| Controller | `controller/VoucherController.java` |
| Exception | `exception/VoucherException.java` |
| View | `src/main/resources/templates/cart.html` |
| Seed data | `config/DataInitializer.java` |

## 7. Kết luận

Thiết kế này giải quyết được 4 bẫy chính của đề bài:

- Không vượt quá số lượng voucher nhờ khóa `PESSIMISTIC_WRITE`.
- Không cho một user dùng lại một voucher nhờ kiểm tra service và unique constraint `(user_id, voucher_id)`.
- Chặn voucher `INACTIVE`, chưa tới hạn hoặc đã hết hạn tại service.
- Controller bắt exception và trả về view giỏ hàng với thông báo thân thiện, không để người dùng gặp lỗi 500.
