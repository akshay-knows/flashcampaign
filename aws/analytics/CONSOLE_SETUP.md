# FlashCampaign campaign analytics — AWS Console setup

This guide describes the AWS resources expected by the code in this branch. It does not create resources automatically.

## 1. Choose one AWS Region

Create SQS, the Lambda functions, SNS, the Athena workgroup and API Gateway in one Region. Use the same Region as the S3 bucket and, when deployed, the Redemption Service.

Choose a globally unique S3 bucket name, for example `flashcampaign-analytics-<account-id>-<region>`.

## 2. Create the S3 bucket

1. Open **S3 → Create bucket**.
2. Keep **Block all public access** enabled.
3. Keep server-side encryption enabled.
4. The object prefixes will be created as data arrives:
   - `campaign-analytics/events/`
   - `campaign-analytics/athena-results/`
5. Do not add a public bucket policy.

The SQS event Lambda writes one JSON event per object:

```text
s3://<bucket>/campaign-analytics/events/event_date=YYYY-MM-DD/<eventId>.json
```

A duplicate delivery for the same event ID writes the same key.

## 3. Create Athena workgroup and table

1. Open **Athena → Workgroups → Create workgroup**.
2. Name it `campaign-analytics`.
3. Set query results to `s3://<bucket>/campaign-analytics/athena-results/`.
4. Create the workgroup.
5. In the Athena query editor, select the workgroup and run:
   - `athena/01_create_database.sql`
   - Replace `YOUR_ANALYTICS_BUCKET` in `athena/02_create_redemption_events_table.sql`, then run it.
6. Use `athena/03_sample_daily_campaign_report.sql` after events arrive. Change the sample date to the UTC event date.

The table uses partition projection. A Glue crawler/ETL job is not needed; Athena uses the Glue Data Catalog for table metadata.

## 4. Create SQS queues

1. Create a standard queue named `flashcampaign-redemption-analytics-dlq`.
2. Create a standard queue named `flashcampaign-redemption-analytics`.
3. Configure the second queue to use the DLQ above with a maximum receive count of **5**.
4. Set the main queue visibility timeout to at least six times the event Lambda timeout. For a 30-second Lambda timeout, use **180 seconds**.
5. Copy the main queue URL and ARN.

SQS delivery is at-least-once. The S3 writer is idempotent by event ID.

## 5. Create IAM roles

Create roles with trusted entity **AWS service → Lambda** or **AWS service → ECS tasks**.

- ECS Redemption Service **task role**: add `iam/redemption-service-sqs-publish-policy.json`. Replace Region and account ID. This belongs on the task role, not just the ECS task execution role.
- SQS event Lambda role: attach managed `AWSLambdaBasicExecutionRole` and `iam/analytics-s3-writer-lambda-policy.json`. Replace Region, account and bucket placeholders.
- API Lambda role: attach `AWSLambdaBasicExecutionRole` and `iam/campaign-analytics-api-lambda-policy.json`.
- Scheduled report Lambda role: attach `AWSLambdaBasicExecutionRole` and `iam/daily-campaign-report-lambda-policy.json`.

The Athena policies are starter policies for the console walkthrough. After verification, narrow Athena and Glue permissions to the workgroup and exact catalog resources supported by your AWS account.

## 6. Build the Lambda JAR

From the repository root:

```powershell
mvn -pl campaign-analytics-lambda -am clean package
```

Upload `campaign-analytics-lambda/target/campaign-analytics-lambda.jar` to each Lambda function. It contains all three handlers. Choose runtime **Java 17 on Amazon Linux 2023** (runtime identifier `java17.al2023`).

### Function A — SQS event to S3

- Name: `flashcampaign-analytics-s3-writer`
- Handler: `com.flashcampaign.analytics.lambda.handler.RedemptionEventS3Handler`
- Timeout: 30 seconds; memory: 512 MB
- Environment:
  - `ANALYTICS_S3_BUCKET=<bucket-name>`
  - `ANALYTICS_S3_PREFIX=campaign-analytics/events/`

Add the main SQS queue as a trigger:
- Batch size: 10
- Enable **Report batch item failures** (`ReportBatchItemFailures`) in the event source mapping.

### Enable publishing in the Redemption Service

When the Redemption Service runs in ECS, attach the SQS send policy to its task role and set:

- `ANALYTICS_OUTBOX_PUBLISHER_ENABLED=true`
- `ANALYTICS_SQS_QUEUE_URL=<main-queue-url>`

The relay scans every five seconds, claims up to ten outbox rows, sends each message and marks it PUBLISHED after SQS accepts it. Failures return to PENDING with exponential backoff; rows that exceed configured attempts become FAILED.

Keep the flag false for local development until AWS credentials and queue configuration exist. Never put static AWS keys in application properties.

### Function B — scheduled daily report

Create an SNS topic:
1. Open **SNS → Topics → Create topic → Standard**.
2. Name it `flashcampaign-daily-campaign-reports`.
3. Add an email subscription and confirm it using the message SNS sends.

Create the report Lambda:
- Name: `flashcampaign-daily-campaign-report`
- Handler: `com.flashcampaign.analytics.lambda.handler.DailyCampaignReportHandler`
- Timeout: 120 seconds; memory: 512 MB
- Environment:
  - `ATHENA_DATABASE=campaign_analytics`
  - `ATHENA_TABLE=campaign_analytics.redemption_events`
  - `ATHENA_WORKGROUP=campaign-analytics`
  - `ATHENA_OUTPUT_LOCATION=s3://<bucket>/campaign-analytics/athena-results/`
  - `ATHENA_QUERY_TIMEOUT_SECONDS=90`
  - `SNS_TOPIC_ARN=<topic-arn>`

Create an **EventBridge Scheduler** schedule to invoke it daily at **02:00 UTC**. The Lambda reports the previous UTC calendar day. SNS sends a plain-text email message (not an HTML report attachment).

### Function C — on-demand analytics API

Create an API Lambda:
- Name: `flashcampaign-campaign-analytics-api`
- Handler: `com.flashcampaign.analytics.lambda.handler.CampaignAnalyticsApiHandler`
- Timeout: 25 seconds; memory: 512 MB
- Environment:
  - `ATHENA_DATABASE=campaign_analytics`
  - `ATHENA_TABLE=campaign_analytics.redemption_events`
  - `ATHENA_WORKGROUP=campaign-analytics`
  - `ATHENA_OUTPUT_LOCATION=s3://<bucket>/campaign-analytics/athena-results/`
  - `ATHENA_QUERY_TIMEOUT_SECONDS=20`

Create an API Gateway **REST API** with Lambda proxy integration for:

| Method | Resource | Purpose |
|---|---|---|
| GET | `/analytics/campaigns` | Campaign-wise summary |
| GET | `/analytics/campaigns/{campaignId}` | One campaign summary |
| GET | `/analytics/campaigns/{campaignId}/daily` | Daily breakdown for one campaign |

Deploy a stage such as `v1`. Configure authorization (AWS IAM is a good starting point); do not expose an unauthenticated public endpoint. Bruno can call an IAM-authorized API using AWS Signature Version 4.

Query parameters are `startDate=YYYY-MM-DD` and `endDate=YYYY-MM-DD`. If omitted, the API defaults to the previous UTC day.

## 7. End-to-end verification

1. Start the Redemption Service with the publisher enabled and the SQS queue URL set.
2. Use the existing Bruno collection to reserve and confirm an offer.
3. Query `redemption_analytics_outbox`; the RESERVED and CONFIRMED rows should progress to PUBLISHED.
4. Check SQS metrics, then the S3 `campaign-analytics/events/event_date=...` prefix.
5. Run the Athena sample SQL for that UTC event date.
6. Invoke the daily report Lambda manually with `{}` and confirm the SNS email arrives.
7. Call the API Gateway endpoints using a signed request.

Outbox inspection query:

```sql
SELECT event_type, delivery_status, COUNT(*) AS row_count
FROM redemption_analytics_outbox
GROUP BY event_type, delivery_status
ORDER BY event_type, delivery_status;
```

## Operational notes

- Inspect SQS DLQ messages and Lambda logs before redriving a failed message.
- One-object-per-event storage is intentionally simple for a portfolio workload. At higher volume, compact files or introduce Firehose.
- Athena charges for data scanned; always filter by `event_date`.
- Counts represent successful reservation creation events. Failed eligibility attempts are not persisted by the current Redemption Service.
