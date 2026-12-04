package com.sanitation.management.service_request.service;



import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.admin.repository.AdministratorRepository;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.service_qoutation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.dto.AdminResponse;
import com.sanitation.management.service_request.dto.AdminServiceRequest;
import com.sanitation.management.service_request.dto.AdminServiceRequestResponse;
import com.sanitation.management.service_request.dto.CreateServiceRequestDto;
import com.sanitation.management.service_request.dto.CustomerResponse;
import com.sanitation.management.service_request.dto.CustomerServiceRequestResponse;
import com.sanitation.management.service_request.dto.DistrictResponseDto;
import com.sanitation.management.service_request.entity.GhanaDistrict;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.entity.ServiceType;
import com.sanitation.management.service_request.repository.GhanaDistrictRepository;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;


import java.time.LocalDateTime;
@Service
@RequiredArgsConstructor
public class ServiceRequestServiceImp
implements ServiceRequestService {
    private static final String MESSAGE = "SUCCESSFUL";

    private final ServiceRequestRepository serviceRequestRepository;
    private final CustomerRepository customerRepository;
    private final GhanaDistrictRepository ghanaDistrictRepository;
    private final ServiceQuotationRepository quotationRepository;
    private final AdministratorRepository administratorRepository;

    @Override
    public CustomerServiceRequestResponse createServiceRequest(CreateServiceRequestDto request) {


        //todo: create custom exception for this
        var customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new RuntimeException("customer not available"));

        //todo: custom exception
        var ghanaDistrict = ghanaDistrictRepository.findById(request.districtId())
                .orElseThrow(() -> new RuntimeException("district not found"));


        return savingAndCreatingCustomerServiceResponse(request, customer, ghanaDistrict);
    }


    @Override
    @Transactional
    public AdminServiceRequestResponse getCustomerRequest(Long id) {

        var serviceRequest = serviceRequestRepository.findById(id)

                .orElseThrow(() -> new RuntimeException("request not found"));

        return adminServiceRequestResponse(serviceRequest);
    }

    @Override
    @Transactional
    public Page<AdminServiceRequestResponse> getAllCustomerRequest( Pageable pageable) {

        return serviceRequestRepository.findAll(pageable)
                .map(this::adminServiceRequestResponse);
    }


    @Transactional
    @Override
    public AdminServiceRequestResponse updateCustomerRequest(AdminServiceRequest request, Long id) {
        //todo: custom exception
        var serviceRequest = serviceRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("service request not found"));

        boolean statusChanged = (request.serviceRequestStatus() != null) &&
                request.serviceRequestStatus() != serviceRequest.getServiceRequestStatus();

        validateRequest(serviceRequest);

        updateRequestStatus(request,serviceRequest);
        handleRejection(request,serviceRequest);


        updateTimeStamps(serviceRequest,request,statusChanged);

        serviceRequestRepository.save(serviceRequest);

        return adminServiceRequestResponse(serviceRequest);
    }

    @Transactional
    @Override
    public void deleteCustomerRequest(Long id) {
        var serviceRequest = serviceRequestRepository.findById(id)
                //todo: create custom exception
                .orElseThrow(() -> new RuntimeException("request not found"));

        //todo: create custom exception
         quotationRepository.findByServiceRequest(serviceRequest)
                .ifPresent(q-> quotationRepository.delete(q));



        serviceRequestRepository.delete(serviceRequest);


    }

    private CustomerServiceRequestResponse savingAndCreatingCustomerServiceResponse(CreateServiceRequestDto request, Customer customer, GhanaDistrict ghanaDistrict) {


        var districtInfo = buildDistrictResponse(ghanaDistrict);


        ServiceType serviceType = request.serviceType();

        String description = request.description() == null ?
                null : request.description().trim();


        String address = request.address().trim();
        LocalDateTime createdAt = LocalDateTime.now();

        LocalDateTime preferredDate = request.preferredDate();
        if (preferredDate.isBefore(LocalDateTime.now())) {
            //todo: custom exception
            throw new RuntimeException("date can not be in the past");
        }
        var newService = ServiceRequest.builder()
                .serviceType(serviceType)
                .createdAt(createdAt)
                .address(address)
                .description(description)
                .customer(customer)
                .preferredDate(preferredDate)
                .district(ghanaDistrict)
                .build();
        serviceRequestRepository.save(newService);

        return new CustomerServiceRequestResponse(
                MESSAGE,
                newService.getServiceType(),
                districtInfo,
                newService.getAddress(),
                newService.getPreferredDate(),
                newService.getServiceRequestStatus());


    }

    private DistrictResponseDto buildDistrictResponse(GhanaDistrict district) {

        return new DistrictResponseDto(
                district.getId(),
                district.getName(),
                district.getRegion()
        );
    }

    private AdminServiceRequestResponse adminServiceRequestResponse(ServiceRequest request) {
        var customer = buildCustomerResponse(request);
       var district = buildDistrictResponse(request.getDistrict());
       var administrator = buildAdminResponse(request.getAdministrator());

        return new AdminServiceRequestResponse(
                request.getId(),
                customer,
                request.getServiceType(),
                request.getDescription(),
                district,
                request.getAddress(),
                request.getPreferredDate(),
                request.getServiceRequestStatus(),
                administrator,
                request.getDecidedAt(),
                request.getRejectionReason(),
                request.getCompletedAt(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }

    private CustomerResponse buildCustomerResponse(ServiceRequest request) {
        Customer customer = request.getCustomer();

        return new CustomerResponse(
                customer.getId(),
                customer.getFirstName(),
                customer.getLastName(),
                customer.getEmail(),
                customer.getPhoneNumber());
    }

    private void validateRequest(ServiceRequest request) {

        if (request.getServiceRequestStatus() == ServiceRequestStatus.COMPLETED) {
            //todo:
            throw new RuntimeException("Cannot modify completed request");
        }
    }

    private void updateRequestStatus(AdminServiceRequest adminServiceRequest, ServiceRequest serviceRequest) {
        var serviceRequestStatus = adminServiceRequest.serviceRequestStatus();

        if (adminServiceRequest.serviceRequestStatus() != null &&
                adminServiceRequest.serviceRequestStatus() != serviceRequest.getServiceRequestStatus()) {

            if (adminServiceRequest.administratorId() == null) {
                //todo:
                throw new RuntimeException("admin id cannot be null ");
            }
            //todo:
            var admin = administratorRepository.findById(adminServiceRequest.administratorId())
                    .orElseThrow(()-> new RuntimeException("admin not found"));

            serviceRequest.setServiceRequestStatus(serviceRequestStatus);
            serviceRequest.setAdministrator(admin);

        }

    }


    private void handleRejection(AdminServiceRequest adminServiceRequest, ServiceRequest serviceRequest) {
        var rejectionReason = adminServiceRequest.rejectionReason() == null ?
                null : adminServiceRequest.rejectionReason().trim();

        if (adminServiceRequest.serviceRequestStatus() == ServiceRequestStatus.REJECTED &&
                (rejectionReason == null || rejectionReason.isBlank())) {
            //todo:
            throw new RuntimeException("rejection reason can not be null");
        }


        if (adminServiceRequest.serviceRequestStatus() != null && adminServiceRequest.serviceRequestStatus() != ServiceRequestStatus.REJECTED) {
            serviceRequest.setRejectionReason(null);

        }

        if(adminServiceRequest.serviceRequestStatus() == ServiceRequestStatus.REJECTED){
            serviceRequest.setRejectionReason(rejectionReason);
        }

    }

    private void updateTimeStamps(ServiceRequest serviceRequest, AdminServiceRequest adminServiceRequest, boolean statusChange) {

        if (adminServiceRequest.serviceRequestStatus() != null ) {
            if (adminServiceRequest.serviceRequestStatus() == ServiceRequestStatus.COMPLETED) {
                var completedAt = LocalDateTime.now();
                serviceRequest.setCompletedAt(completedAt);
            }

                if (statusChange && (adminServiceRequest.serviceRequestStatus() == ServiceRequestStatus.REJECTED ||
                        adminServiceRequest.serviceRequestStatus() == ServiceRequestStatus.SCHEDULED
                )) {
                    var decidedAt = LocalDateTime.now();
                    serviceRequest.setDecidedAt(decidedAt);

                }


        }
        LocalDateTime updatedAt = LocalDateTime.now();
        serviceRequest.setUpdatedAt(updatedAt);
    }

    private AdminResponse buildAdminResponse(Administrator administrator){
        if(administrator == null){
            return null;
        }
        return new AdminResponse(
                administrator.getId(),
                administrator.getFirstName(),
                administrator.getLastName(),
                administrator.getEmail()
                );
    }
}