package com.resolveit.repository;

import com.resolveit.entity.Category;
import com.resolveit.enums.Role;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface CategoryRepository extends JpaRepository<Category, Long> {

}
