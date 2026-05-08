#!/bin/bash
set -e

BUCKET_NAME="${AWS_S3_BUCKET_NAME:-banking-audit-reports}"
REGION="${DEFAULT_REGION:-us-east-1}"

echo "[init-s3] Creating bucket: s3://${BUCKET_NAME}"
awslocal s3 mb "s3://${BUCKET_NAME}" --region "${REGION}"

echo "[init-s3] Bucket ready."
