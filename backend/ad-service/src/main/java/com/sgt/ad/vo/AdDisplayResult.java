package com.sgt.ad.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdDisplayResult {
    private Long adId;
    private Long productId;
    private String slotCode;
    private BigDecimal bid;
    private BigDecimal pCtr;
    private BigDecimal eCPM;
}
