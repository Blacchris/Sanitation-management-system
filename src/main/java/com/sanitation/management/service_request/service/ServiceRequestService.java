package com.sanitation.management.service_request.service;

import com.sanitation.management.service_request.dto.UpdateStatusDto;
import com.sanitation.management.service_request.dto.AdminServiceRequestResponse;
import com.sanitation.management.service_request.dto.CreateServiceRequestDto;
import com.sanitation.management.service_request.dto.CustomerServiceRequestResponse;
import com.sanitation.management.service_request.dto.ServiceRequestSummary;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


public interface ServiceRequestService {

    CustomerServiceRequestResponse createServiceRequest(CreateServiceRequestDto request);

    AdminServiceRequestResponse getCustomerRequestById(Long id);

  Page<ServiceRequestSummary> getAllCustomerRequest(ServiceRequestStatus status, Pageable pageable);

    AdminServiceRequestResponse updateCustomerRequest(UpdateStatusDto request, Long id,Long adminId);

    void deleteCustomerRequest(Long id);

}
