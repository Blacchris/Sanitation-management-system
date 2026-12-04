package com.sanitation.management.service_request.service;

import com.sanitation.management.service_request.dto.AdminServiceRequest;
import com.sanitation.management.service_request.dto.AdminServiceRequestResponse;
import com.sanitation.management.service_request.dto.CreateServiceRequestDto;
import com.sanitation.management.service_request.dto.CustomerServiceRequestResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;




public interface ServiceRequestService {

    CustomerServiceRequestResponse createServiceRequest(CreateServiceRequestDto request);

    AdminServiceRequestResponse getCustomerRequest(Long id);

  Page<AdminServiceRequestResponse> getAllCustomerRequest(@PageableDefault(size = 10) Pageable pageable);

    AdminServiceRequestResponse updateCustomerRequest(AdminServiceRequest request,Long id);

    void deleteCustomerRequest(Long id);

}
