package com.resolveit.repository;

import com.resolveit.entity.UserAccount;
import com.resolveit.enums.Role;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long>, JpaSpecificationExecutor<UserAccount> {
    Optional<UserAccount> findByEmail(String email);
    long countByRole(Role role);
    List<UserAccount> findByRoleAndActiveTrue(Role role);
}
