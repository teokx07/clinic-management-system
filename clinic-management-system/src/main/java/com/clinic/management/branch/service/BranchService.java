
package com.clinic.management.branch.service;

import com.clinic.management.branch.dto.BranchRequest;
import com.clinic.management.branch.dto.BranchResponse;
import com.clinic.management.branch.entity.Branch;
import com.clinic.management.branch.repository.BranchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    public BranchResponse createBranch(BranchRequest request) {
        validateRequest(request);

        String email = normalizeEmail(request.email());

        if (branchRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException(
                    "A branch with this email already exists."
            );
        }

        if (branchRepository.existsByBranchNameIgnoreCaseAndCityIgnoreCase(
                request.branchName().trim(),
                request.city().trim()
        )) {
            throw new IllegalArgumentException(
                    "A branch with this name already exists in this city."
            );
        }

        Branch branch = new Branch();

        applyRequest(branch, request);
        branch.setActive(true);

        return toResponse(branchRepository.save(branch));
    }

    @Transactional(readOnly = true)
    public BranchResponse getBranch(Long branchId) {
        return toResponse(findBranch(branchId));
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> getAllActiveBranches() {
        return branchRepository.findAll()
                .stream()
                .filter(Branch::isActive)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> getAllBranches() {
        return branchRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public BranchResponse updateBranch(
            Long branchId,
            BranchRequest request
    ) {
        validateRequest(request);

        Branch branch = findBranch(branchId);
        String email = normalizeEmail(request.email());

        if (branchRepository.existsByEmailIgnoreCaseAndBranchIdNot(
                email,
                branchId
        )) {
            throw new IllegalArgumentException(
                    "Another branch already uses this email."
            );
        }

        boolean duplicateName = branchRepository
                .existsByBranchNameIgnoreCaseAndCityIgnoreCase(
                        request.branchName().trim(),
                        request.city().trim()
                );

        if (duplicateName) {
            boolean sameBranch =
                    branch.getBranchName().equalsIgnoreCase(
                            request.branchName().trim()
                    )
                            && branch.getCity().equalsIgnoreCase(
                            request.city().trim()
                    );

            if (!sameBranch) {
                throw new IllegalArgumentException(
                        "A branch with this name already exists in this city."
                );
            }
        }

        applyRequest(branch, request);

        return toResponse(branchRepository.save(branch));
    }

    public void deactivateBranch(Long branchId) {
        Branch branch = findBranch(branchId);
        branch.setActive(false);
        branchRepository.save(branch);
    }

    public void reactivateBranch(Long branchId) {
        Branch branch = findBranch(branchId);
        branch.setActive(true);
        branchRepository.save(branch);
    }

    private Branch findBranch(Long branchId) {
        return branchRepository.findById(branchId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Branch not found."
                ));
    }

    private void validateRequest(BranchRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "Branch information is required."
            );
        }

        requireText(request.branchName(), "Branch name");
        requireText(request.phone(), "Phone number");
        requireText(request.email(), "Email");
        requireText(request.address(), "Address");
        requireText(request.city(), "City");
        requireText(request.state(), "State");
        requireText(request.postcode(), "Postcode");

        if (request.consultationFee() == null) {
            throw new IllegalArgumentException(
                    "Consultation fee is required."
            );
        }

        if (request.consultationFee().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Consultation fee cannot be negative."
            );
        }

        if (request.consultationFee().scale() > 2) {
            throw new IllegalArgumentException(
                    "Consultation fee cannot have more than two decimal places."
            );
        }

        if (!request.email().trim().matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
        )) {
            throw new IllegalArgumentException(
                    "Please provide a valid email address."
            );
        }
    }

    private void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void applyRequest(
            Branch branch,
            BranchRequest request
    ) {
        branch.setBranchName(request.branchName().trim());
        branch.setPhone(request.phone().trim());
        branch.setEmail(normalizeEmail(request.email()));
        branch.setAddress(request.address().trim());
        branch.setCity(request.city().trim());
        branch.setState(request.state().trim());
        branch.setPostcode(request.postcode().trim());
        branch.setConsultationFee(request.consultationFee());
    }

    private BranchResponse toResponse(Branch branch) {
        return new BranchResponse(
                branch.getBranchId(),
                branch.getBranchName(),
                branch.getPhone(),
                branch.getEmail(),
                branch.getAddress(),
                branch.getCity(),
                branch.getState(),
                branch.getPostcode(),
                branch.getConsultationFee(),
                branch.isActive()
        );
    }
}
