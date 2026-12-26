package io.github.mohsenbernaoui.learning.catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface CourseRepository extends JpaRepository<Course, Long> {

    @Query("""
            select c from Course c
            where c.published and (lower(c.title) like lower(concat('%', :q, '%'))
                  or lower(c.summary) like lower(concat('%', :q, '%')))
            order by c.id desc
            limit 60
            """)
    List<Course> search(String q);

    List<Course> findByOwnerIdOrderByIdDesc(String ownerId);
}
