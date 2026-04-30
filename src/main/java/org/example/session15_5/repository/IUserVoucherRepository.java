package org.example.session15_5.repository;

import org.example.session15_5.model.UserVoucher;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IUserVoucherRepository extends JpaRepository<UserVoucher, Long> {
    boolean existsByUserIdAndVoucherId(Long userId, Long voucherId);

    @EntityGraph(attributePaths = {"user", "voucher"})
    List<UserVoucher> findAllByOrderByUsedAtDesc();
}
