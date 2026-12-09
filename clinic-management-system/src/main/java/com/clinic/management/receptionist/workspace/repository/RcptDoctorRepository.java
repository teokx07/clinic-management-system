package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.RcptDoctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RcptDoctorRepository extends JpaRepository<RcptDoctor, Long> {

    /** branchId 0 = any branch; activeFilter: 0 = all, 1 = active, 2 = inactive; keyword "" = any. */
    @Query("""
            select d from RcptDoctor d
            where (:branchId = 0 or d.branchId = :branchId)
              and (:activeFilter = 0 or (:activeFilter = 1 and d.active = true) or (:activeFilter = 2 and d.active = false))
              and (:keyword = '' or lower(d.fullName) like lower(concat('%', :keyword, '%'))
                   or lower(coalesce(d.specialization, '')) like lower(concat('%', :keyword, '%'))
                   or str(d.id) = :keyword)
            order by d.fullName asc
            """)
    List<RcptDoctor> search(@Param("keyword") String keyword, @Param("branchId") long branchId,
                        @Param("activeFilter") int activeFilter);

    List<RcptDoctor> findByActiveTrueOrderByFullNameAsc();
}
