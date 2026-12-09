package com.sanitation.management.service_request.service;

import com.sanitation.management.service_request.dto.*;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@NullMarked
public interface ServiceRequestService {

    CustomerServiceRequestResponse createServiceRequest(Long customerId ,CreateServiceRequestDto request);

    AdminServiceRequestResponse getCustomerRequestById(Long id);

  Page<ServiceRequestSummary> getAllCustomerRequest(ServiceRequestStatus status, Pageable pageable);

    AdminServiceRequestResponse updateCustomerRequest(UpdateStatusDto request, Long id,Long adminId);

    CustomerServiceRequestResponse getMyRequestById(Long customerId, Long id);
    Page<ServiceRequestSummary> getMyRequests(
            Long customerId, @Nullable ServiceRequestStatus status, Pageable pageable)
    void deleteCustomerRequest(Long id);

    List<RegionOptionDto> getAllRegions();

    List<DistrictResponseDto> getDistrictsByRegionId(Long regionId);

}
