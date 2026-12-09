package com.sanitation.management.service_request.service;



import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.admin.repository.AdministratorRepository;
import com.sanitation.management.common.exception.CustomerNotFoundException;
import com.sanitation.management.common.exception.DistrictNotFoundException;
import com.sanitation.management.common.exception.InvalidPreferredDateException;
import com.sanitation.management.common.exception.InvalidServiceRequestException;
import com.sanitation.management.common.exception.RejectionReasonRequiredException;
import com.sanitation.management.common.exception.ServiceRequestNotFoundException;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.service_quotation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.dto.AdminResponse;
import com.sanitation.management.service_request.dto.UpdateStatusDto;
import com.sanitation.management.service_request.dto.AdminServiceRequestResponse;
import com.sanitation.management.service_request.dto.CreateServiceRequestDto;
import com.sanitation.management.service_request.dto.CustomerResponse;
import com.sanitation.management.service_request.dto.CustomerServiceRequestResponse;
import com.sanitation.management.service_request.dto.DistrictResponseDto;
import com.sanitation.management.service_request.dto.ServiceRequestSummary;
import com.sanitation.management.service_request.entity.GhanaDistrict;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.GhanaDistrictRepository;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import org.jspecify.annotations.NullMarked;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@NullMarked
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

        if(request.preferredDate().isBefore(LocalDateTime.now())){
            throw new InvalidPrefferedDateException("date can not be in the past");
        }

        var customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new CustomerNotFoundException("customer not available"));

        var ghanaDistrict = ghanaDistrictRepository.findById(request.districtId())
                .orElseThrow(() -> new DistrictNotFoundException("district not found"));

        var newService = toEntity(request,customer,ghanaDistrict);

        serviceRequestRepository.save(newService);

        return toResponse(newService);
    }


    @Override
    @Transactional
    public AdminServiceRequestResponse getCustomerRequestById(Long id) {
        var serviceRequest = serviceRequestRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ServiceRequestNotFoundException("service request not found"));

        return toAdminResponse(serviceRequest);
    }

    @Override
    @Transactional
    public Page<ServiceRequestSummary> getAllCustomerRequest(ServiceRequestStatus status, Pageable pageable) {

        return serviceRequestRepository.findByServiceRequestStatus(status,pageable)
                .map(this::toSummary);
    }


    @Transactional
    @Override
    public AdminServiceRequestResponse updateCustomerRequest(UpdateStatusDto request, Long id,Long adminId) {

        var serviceRequest = serviceRequestRepository.findWithDetailsById(id).orElseThrow(
                ()-> new ServiceRequestNotFoundException("service request not found")
        );

        var next = request.serviceRequestStatus();
        if(!serviceRequest.getServiceRequestStatus().canMoveTo(next)){
            throw new InvalidServiceRequestException("cannot move from "+ serviceRequest.getServiceRequestStatus() + " to " + next);
        }

        var now = LocalDateTime.now();
        switch (next){
            case REJECTED ->{
                 var   reason = request.rejectionReason() == null?
                    null : request.rejectionReason().trim();
                 if(reason == null || reason.isBlank()){
                     throw new RejectionReasonRequiredException("rejection reason required");
                 }
                 serviceRequest.setRejectionReason(reason);
                 serviceRequest.setAdministrator(administratorRepository.getReferenceById(adminId));
                 serviceRequest.setDecidedAt(now);
            }
            case IN_PROGRESS -> {}
            case COMPLETED -> serviceRequest.setCompletedAt(now);

            default -> throw new InvalidServiceRequestException("status cannot be found here");
        }

        serviceRequest.setServiceRequestStatus(next);
        serviceRequest.setUpdatedAt(now);
        return toAdminResponse(serviceRequest);
    }

    @Transactional
    @Override
    public void deleteCustomerRequest(Long id) {

        var serviceRequest = serviceRequestRepository.findById(id)
                .orElseThrow(() -> new ServiceRequestNotFoundException("service request not found"));

        quotationRepository.findByServiceRequest(serviceRequest)
                .ifPresent(quotationRepository::delete);

        serviceRequestRepository.delete(serviceRequest);

    }


    private void validateServiceRequest(LocalDateTime dateTime){

        if(dateTime.isBefore(LocalDateTime.now())){

            throw new InvalidPreferredDateException("date can not be in the past");
        }

    }

    private ServiceRequest toEntity(CreateServiceRequestDto request, Customer customer, GhanaDistrict ghanaDistrict){
        return ServiceRequest.builder()
                .district(ghanaDistrict)
                .address(request.address())
                .customer(customer)
                .serviceType(request.serviceType())
                .description(request.description() == null? null : request.description().trim())
                .preferredDate(request.preferredDate())
                .build();
    }

    private CustomerServiceRequestResponse toResponse(ServiceRequest serviceRequest){
        return new CustomerServiceRequestResponse(
                MESSAGE,
                serviceRequest.getServiceType(),
                buildDistrictResponse(serviceRequest.getDistrict()),
                serviceRequest.getAddress(),
                serviceRequest.getPreferredDate(),
                serviceRequest.getServiceRequestStatus()
        );
    }

    private DistrictResponseDto buildDistrictResponse(GhanaDistrict district) {
        return new DistrictResponseDto(
                district.getId(),
                district.getName(),
                district.getRegion()
        );
    }

    private AdminServiceRequestResponse toAdminResponse(ServiceRequest request) {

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

    private ServiceRequestSummary toSummary(ServiceRequest serviceRequest){
        return new ServiceRequestSummary(
                serviceRequest.getId(),
                serviceRequest.getServiceType(),
                serviceRequest.getServiceRequestStatus(),
                serviceRequest.getPreferredDate()
        );
    }
}