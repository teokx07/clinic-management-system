
package com.clinic.management.clinicaltest.repository;

import com.clinic.management.clinicaltest.entity.TestResultHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestResultHistoryRepository
        extends JpaRepository<TestResultHistory, Long> {

    List<TestResultHistory>
    findAllByOrderedTestOrderedTestIdOrderByChangedAtDesc(
            Long orderedTestId
    );
}
