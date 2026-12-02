package com.sanitation.management.service_request.service;

import com.sanitation.management.service_request.dto.AdminServiceRequest;
import com.sanitation.management.service_request.dto.AdminServiceRequestResponse;
import com.sanitation.management.service_request.dto.CustomerCreateServiceRequestDto;
import com.sanitation.management.service_request.dto.CustomerServiceRequestResponse;

import java.util.List;

public interface ServiceRequestService {

    CustomerServiceRequestResponse createServiceRequest(CustomerCreateServiceRequestDto request);

    AdminServiceRequestResponse getCustomerRequest(Long id);

    List<AdminServiceRequestResponse> getAllCustomerRequest();

    AdminServiceRequestResponse updateCustomerRequest(AdminServiceRequest request);


}
