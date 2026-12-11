package com.sanitation.management.service_request.service;



import com.sanitation.management.admin.entity.Administrator;
import com.sanitation.management.admin.repository.AdministratorRepository;
import com.sanitation.management.common.exception.*;
import com.sanitation.management.customer.entity.Customer;
import com.sanitation.management.customer.repository.CustomerRepository;
import com.sanitation.management.notification.entity.Notification;
import com.sanitation.management.notification.entity.NotificationStatus;
import com.sanitation.management.notification.repository.NotificationRepository;
import com.sanitation.management.payment.entity.PaymentStatus;
import com.sanitation.management.payment.repository.PaymentRepository;
import com.sanitation.management.service_quotation.repository.ServiceQuotationRepository;
import com.sanitation.management.service_request.dto.*;
import com.sanitation.management.service_request.entity.GhanaDistrict;
import com.sanitation.management.service_request.entity.ServiceRequest;
import com.sanitation.management.service_request.entity.ServiceRequestStatus;
import com.sanitation.management.service_request.repository.GhanaDistrictRepository;
import com.sanitation.management.service_request.repository.GhanaRegionRepository;
import com.sanitation.management.service_request.repository.ServiceRequestRepository;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import com.sanitation.management.review.dto.ReviewResponseDto;
import com.sanitation.management.review.repository.ReviewRepository;
import com.sanitation.management.review.service.ReviewService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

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
    private final GhanaRegionRepository ghanaRegionRepository;
    private final NotificationRepository notificationRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;

    @Override
    public CustomerServiceRequestResponse createServiceRequest(Long customerId, CreateServiceRequestDto request) {

        if(request.preferredDate().isBefore(LocalDateTime.now())){
            throw new InvalidPreferredDateException("date can not be in the past");
        }

        var customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException("customer not available"));

        var ghanaDistrict = ghanaDistrictRepository.findById(request.districtId())
                .orElseThrow(() -> new DistrictNotFoundException("district not found"));

        var newService = toEntity(request,customer,ghanaDistrict);

        serviceRequestRepository.save(newService);

        return toResponse(newService);
    }


    // ---------- Customer: own requests only ----------

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerRequestSummary> getMyRequests(
            Long customerId, @Nullable Collection<ServiceRequestStatus> statuses, Pageable pageable) {

        // Filtering and paging happen in the database; the customer id comes from the JWT.
        Page<ServiceRequest> page = (statuses == null || statuses.isEmpty())
                ? serviceRequestRepository.findByCustomerId(customerId, pageable)
                : serviceRequestRepository.findByCustomerIdAndServiceRequestStatusIn(customerId, statuses, pageable);

        return page.map(this::toCustomerSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerRequestDetail getMyRequestById(Long customerId, Long id) {

        // Ownership is enforced in the query: someone else's request looks like "not found"
        var serviceRequest = serviceRequestRepository.findByIdAndCustomerId(id, customerId)
                .orElseThrow(() -> new ServiceRequestNotFoundException("service request not found"));

        boolean paid = paymentRepository.existsByCustomer_IdAndServiceRequest_IdAndPaymentStatusIn(
                customerId, id, List.of(PaymentStatus.SUCCESS));

        var review = reviewRepository.findByServiceRequest_Id(id).map(ReviewService::toResponse).orElse(null);

        return toCustomerDetail(serviceRequest, paid, review);
    }


    // ---------- Admin ----------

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
                var reason = request.rejectionReason() == null?
                        null : request.rejectionReason().trim();
                if(reason == null || reason.isBlank()){
                    throw new RejectionReasonRequiredException("rejection reason required");
                }
                serviceRequest.setRejectionReason(reason);
                serviceRequest.setAdministrator(administratorRepository.getReferenceById(adminId));
                serviceRequest.setDecidedAt(now);
            }
            case IN_PROGRESS -> {}
            case COMPLETED -> {
                serviceRequest.setCompletedAt(now);

                // Same transaction as the status change: either both are saved or neither is.
                var notification = Notification.builder()
                        .customer(serviceRequest.getCustomer())
                        .serviceRequest(serviceRequest)
                        .notificationStatus(NotificationStatus.COLLECTION_COMPLETED)
                        .title("Service Completed")
                        .message("Your service request #" + serviceRequest.getId()
                                + " has been completed. You can now pay for the service.");
                quotationRepository.findByServiceRequest(serviceRequest).ifPresent(notification::serviceQuotation);
                notificationRepository.save(notification.build());
            }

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

    @Override
    @Transactional(readOnly = true)
    public List<DistrictResponseDto> getDistrictsByRegionId(Long regionId) {

        ghanaRegionRepository.findById(regionId)
                .orElseThrow(() ->
                        new RegionNotFoundException("Region not found")
                );

        return ghanaDistrictRepository.findByRegionId(regionId)
                .stream()
                .sorted(java.util.Comparator.comparing(GhanaDistrict::getName))
                .map(this::buildDistrictResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegionOptionDto> getAllRegions() {

        return ghanaRegionRepository
                .findAll(org.springframework.data.domain.Sort.by("name"))
                .stream()
                .map(region -> new RegionOptionDto(
                        region.getId(),
                        region.getName()
                ))
                .toList();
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
                district.getName());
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

    private CustomerRequestSummary toCustomerSummary(ServiceRequest r) {
        var district = r.getDistrict();
        return new CustomerRequestSummary(
                r.getId(),
                r.getServiceType(),
                r.getServiceRequestStatus(),
                r.getPreferredDate(),
                r.getCreatedAt(),
                district.getName(),
                district.getRegion().getName(),
                r.getAddress()
        );
    }

    private CustomerRequestDetail toCustomerDetail(ServiceRequest r, boolean paid, ReviewResponseDto review) {
        var district = r.getDistrict();
        var region = district.getRegion();
        return new CustomerRequestDetail(
                r.getId(),
                r.getServiceType(),
                r.getDescription(),
                district.getId(),
                district.getName(),
                region.getId(),
                region.getName(),
                r.getAddress(),
                r.getPreferredDate(),
                r.getServiceRequestStatus(),
                r.getCreatedAt(),
                r.getUpdatedAt(),
                r.getDecidedAt(),
                r.getRejectionReason(),
                r.getRejectedBy(),
                r.getCompletedAt(),
                paid,
                review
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