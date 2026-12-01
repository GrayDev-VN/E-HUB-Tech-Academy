package com.ehub.repository;

import com.ehub.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

// lớp này là lớp giao tiếp với PostgreSQL, vì kế thừa JpaRepository nên sẽ có sẵn các phương thức như findAll(), findById(), save(), deleteById()
@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {
}
