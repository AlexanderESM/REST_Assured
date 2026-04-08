package net.orekhov.banking.model.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TransferResponse {
    private Integer id;
    private Integer fromAccountId;
    private Integer toAccountId;
    private BigDecimal amount;
    private String status;
    private String idempotencyKey;
}
