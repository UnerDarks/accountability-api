package com.domanitech.accountability.modules.reviews.review.response;

public record ReviewProgressResponse(

        int totalItems,
        int approved,
        int rejected,
        int needsInfo,
        int flagged,
        int pending

) {}