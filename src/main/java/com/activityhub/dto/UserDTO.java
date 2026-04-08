package com.activityhub.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {
    private Long id;
    private String name;
    private String email;
    private String role;
    private String studentId;
    
    @JsonProperty("isVerified")
    private boolean isVerified;
    
    @JsonProperty("isApproved")
    private boolean isApproved;
}
