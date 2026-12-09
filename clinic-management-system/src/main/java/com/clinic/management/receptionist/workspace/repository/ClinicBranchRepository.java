package com.clinic.management.receptionist.workspace.repository;

import com.clinic.management.receptionist.workspace.entity.ClinicBranch;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ClinicBranchRepository extends JpaRepository<ClinicBranch, Long> {

    boolean existsByBranchCodeIgnoreCase(String branchCode);

    List<ClinicBranch> findByActiveTrueOrderByBranchNameAsc();

    /** activeFilter: 0 = all, 1 = active only, 2 = inactive only. */
    @Query("""
            select b from ClinicBranch b
            where (:activeFilter = 0
                   or (:activeFilter = 1 and b.active = true)
                   or (:activeFilter = 2 and b.active = false))
              and (:keyword = ''
                   or b.id = :idMatch
                   or lower(b.branchCode) like lower(concat('%', :keyword, '%'))
                   or lower(b.branchName) like lower(concat('%', :keyword, '%'))
                   or lower(b.city) like lower(concat('%', :keyword, '%'))
                   or lower(b.state) like lower(concat('%', :keyword, '%')))
            order by b.id
            """)
    List<ClinicBranch> search(@Param("keyword") String keyword,
                              @Param("idMatch") long idMatch,
                              @Param("activeFilter") int activeFilter);
}
