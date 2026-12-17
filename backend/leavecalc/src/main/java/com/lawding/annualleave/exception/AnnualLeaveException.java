package com.lawding.annualleave.exception;

import lombok.Getter;

@Getter
public class AnnualLeaveException extends RuntimeException {

    private final AnnualLeaveErrorCode errorCode;

    public AnnualLeaveException(AnnualLeaveErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
    public AnnualLeaveException(AnnualLeaveErrorCode errorCode, String detailMessage) {
        super(errorCode.getMessage() + " - " + detailMessage);
        this.errorCode = errorCode;
    }
}
