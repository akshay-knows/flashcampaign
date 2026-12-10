
package com.flashcampaign.catalog.campaign.specification;

import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.entity.Campaign;
import jakarta.persistence.criteria.Predicate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Slf4j
public final class CampaignSpecification {

    private CampaignSpecification() {
        // Utility class. Prevent object creation.
    }

    public static Specification<Campaign> withFilters(
            CampaignFilterRequest filters) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (filters == null) {
                log.debug("No campaign filters supplied. Returning all campaigns.");
                return criteriaBuilder.conjunction();
            }

            log.debug(
                    "Building campaign filter specification. status={}, campaignName={}, startDateFrom={}, endDateUntil={}",
                    filters.getStatus(),
                    filters.getCampaignName(),
                    filters.getStartDateFrom(),
                    filters.getEndDateUntil()
            );

            // Filter by campaign status.
            if (filters.getStatus() != null) {

                predicates.add(
                        criteriaBuilder.equal(
                                root.get("status"),
                                filters.getStatus()
                        )
                );

                log.debug("Campaign status filter added: {}", filters.getStatus());
            }

            // Filter by campaign name (case-insensitive partial match).
            if (StringUtils.hasText(filters.getCampaignName())) {

                String campaignName = "%"
                        + filters.getCampaignName()
                        .trim()
                        .toLowerCase(Locale.ROOT)
                        + "%";

                predicates.add(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("campaignName")),
                                campaignName
                        )
                );

                log.debug("Campaign name filter added.");
            }

            // Campaign start date must be on or after the supplied date.
            if (filters.getStartDateFrom() != null) {

                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("startAt"),
                                filters.getStartDateFrom()
                        )
                );

                log.debug(
                        "Campaign start date filter added: {}",
                        filters.getStartDateFrom()
                );
            }

            // Campaign end date must be on or before the supplied date.
            if (filters.getEndDateUntil() != null) {

                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("endAt"),
                                filters.getEndDateUntil()
                        )
                );

                log.debug(
                        "Campaign end date filter added: {}",
                        filters.getEndDateUntil()
                );
            }

            log.debug(
                    "Campaign filter specification created successfully. Total predicates: {}",
                    predicates.size()
            );

            // Combine all supplied filters using AND.
            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}
