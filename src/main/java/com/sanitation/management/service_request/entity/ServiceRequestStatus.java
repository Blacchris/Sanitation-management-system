package com.sanitation.management.service_request.entity;

public enum ServiceRequestStatus {
    PENDING,
    AWAITING_CUSTOMER_RESPONSE,
    REJECTED,
    SCHEDULED,
    IN_PROGRESS,
    COMPLETED;


    public boolean canMoveTo(ServiceRequestStatus next){
        return switch (this){
            case PENDING -> next ==AWAITING_CUSTOMER_RESPONSE || next ==REJECTED;
            case AWAITING_CUSTOMER_RESPONSE -> next == SCHEDULED || next ==REJECTED;
            case SCHEDULED -> next == IN_PROGRESS;
            case IN_PROGRESS -> next == COMPLETED;
            case COMPLETED,REJECTED -> false;



        };
    }


}
