package com.securepay.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "A page of wallet transaction history and pagination metadata.")
public class TransactionHistoryResponse {

    @Schema(description = "Transactions on the current page.")
    private List<TransactionHistoryItemResponse> content;

    @Schema(description = "Zero-based page index.", example = "0")
    private int page;

    @Schema(description = "Maximum number of transactions per page.",
            example = "20")
    private int size;

    @Schema(description = "Total number of matching transactions.", example = "45")
    private long totalElements;

    @Schema(description = "Total number of pages.", example = "3")
    private int totalPages;

    @Schema(description = "Whether this is the final page.", example = "false")
    private boolean last;
}
