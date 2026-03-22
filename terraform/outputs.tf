output "ec2_public_ip" {
  description = "EC2 Elastic IP address"
  value       = aws_eip.app.public_ip
}

output "rds_endpoint" {
  description = "RDS MySQL endpoint"
  value       = aws_db_instance.mysql.endpoint
  sensitive   = true
}

output "cloudfront_domain" {
  description = "CloudFront CDN domain name"
  value       = aws_cloudfront_distribution.cdn.domain_name
}

output "s3_backup_bucket" {
  description = "S3 bucket name for MySQL backups"
  value       = aws_s3_bucket.backups.bucket
}

output "sns_alert_topic" {
  description = "SNS topic ARN for alerts"
  value       = aws_sns_topic.alerts.arn
}
