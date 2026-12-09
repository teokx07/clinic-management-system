package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RcptClinicalTestType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RcptClinicalTestTypeRepository extends JpaRepository<RcptClinicalTestType, Long> {

    /** activeFilter: 0 = all, 1 = active, 2 = inactive. */
    @Query("""
            select t from RcptClinicalTestType t
            where (:keyword = '' or lower(t.testName) like lower(concat('%', :keyword, '%')))
              and (:activeFilter = 0 or (:activeFilter = 1 and t.active = true) or (:activeFilter = 2 and t.active = false))
            order by t.testName asc
            """)
    List<RcptClinicalTestType> search(@Param("keyword") String keyword, @Param("activeFilter") int activeFilter);

    boolean existsByTestNameIgnoreCase(String testName);

    boolean existsByTestNameIgnoreCaseAndIdNot(String testName, Long id);
}
