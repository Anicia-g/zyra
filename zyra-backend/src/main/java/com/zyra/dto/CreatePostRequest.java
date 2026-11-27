package com.zyra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreatePostRequest {

    @NotBlank(message = "Caption cannot be empty")
    @Size(
        max = 2200,
        message = "Caption must not exceed 2200 characters"
    )
    private String caption;

    @NotBlank(message = "Image URL is required")
    @Size(
        max = 500,
        message = "Image URL must not exceed 500 characters"
    )
    private String imageUrl;
}