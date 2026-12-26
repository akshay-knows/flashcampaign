package com.flashcampaign.analytics.lambda.service;

import com.flashcampaign.analytics.lambda.model.CampaignAnalyticsRow;

import java.time.LocalDate;
import java.util.List;

public class CampaignAnalyticsReportFormatter {

    public String format(LocalDate reportDate, List<CampaignAnalyticsRow> rows) {
        StringBuilder report = new StringBuilder();
        report.append("FlashCampaign daily campaign performance").append(System.lineSeparator());
        report.append("Report date (UTC): ").append(reportDate).append(System.lineSeparator());
        report.append(System.lineSeparator());

        if (rows.isEmpty()) {
            return report.append("No campaign redemption events were recorded for this date.").toString();
        }

        for (CampaignAnalyticsRow row : rows) {
            report.append(row.campaignName() == null ? "Campaign name unavailable" : row.campaignName())
                    .append(" [").append(row.campaignCode()).append("]")
                    .append(System.lineSeparator());
            report.append("  Reservations created: ").append(row.reservationsCreated()).append(System.lineSeparator());
            report.append("  Confirmed orders: ").append(row.confirmedOrders()).append(System.lineSeparator());
            report.append("  Released before confirmation: ")
                    .append(row.releasedBeforeConfirmation()).append(System.lineSeparator());
            report.append("  Cancellations after confirmation: ")
                    .append(row.cancellationsAfterConfirmation()).append(System.lineSeparator());
            report.append("  Expired reservations: ").append(row.expiredReservations()).append(System.lineSeparator());
            report.append("  Gross confirmed discount: ").append(row.currency()).append(" ")
                    .append(row.grossConfirmedDiscount()).append(System.lineSeparator());
            report.append("  Reversed discount: ").append(row.currency()).append(" ")
                    .append(row.reversedDiscount()).append(System.lineSeparator());
            report.append("  Net discount activity: ").append(row.currency()).append(" ")
                    .append(row.netDiscountAmount()).append(System.lineSeparator());
            report.append(System.lineSeparator());
        }
        return report.toString();
    }
}
