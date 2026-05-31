import asyncio
import smtplib
from email.mime.text import MIMEText
from email.mime.multipart import MIMEMultipart
from app.config import settings
from app.utils.logger import logger

class NotificationService:
    @staticmethod
    def _send_email_sync(to_email: str, subject: str, html_content: str):
        """Synchronous SMTP helper executed in a threadpool."""
        if not settings.SMTP_USER or not settings.SMTP_PASSWORD:
            logger.warning("smtp_credentials_missing_skipping_send", to_email=to_email)
            return

        message = MIMEMultipart("alternative")
        message["Subject"] = subject
        message["From"] = f"MedAssist AI <{settings.SMTP_FROM}>"
        message["To"] = to_email

        part = MIMEText(html_content, "html", "utf-8")
        message.attach(part)

        try:
            with smtplib.SMTP(settings.SMTP_HOST, settings.SMTP_PORT, timeout=10) as server:
                server.starttls()
                server.login(settings.SMTP_USER, settings.SMTP_PASSWORD)
                server.sendmail(settings.SMTP_FROM, to_email, message.as_string())
            logger.info("email_sent_successfully", to_email=to_email, subject=subject)
        except Exception as e:
            logger.error("email_delivery_failed", to_email=to_email, error=str(e))
            raise e

    @classmethod
    async def send_email(cls, to_email: str, subject: str, html_content: str):
        """Asynchronously send an email using a background thread."""
        await asyncio.to_thread(cls._send_email_sync, to_email, subject, html_content)

    @classmethod
    async def send_verification_otp(cls, to_email: str, otp_code: str):
        """Send a premium HTML verification email with the 6-digit OTP."""
        subject = f"Verify Your MedAssist AI Account: {otp_code}"
        
        html_content = f"""
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                body {{
                    font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
                    background-color: #f6f9fc;
                    color: #333333;
                    margin: 0;
                    padding: 0;
                }}
                .container {{
                    max-width: 500px;
                    margin: 40px auto;
                    background: #ffffff;
                    border-radius: 12px;
                    overflow: hidden;
                    box-shadow: 0 4px 15px rgba(0, 0, 0, 0.05);
                    border: 1px solid #e1e8ed;
                }}
                .header {{
                    background: linear-gradient(135deg, #0f2027, #203a43, #2c5364);
                    padding: 30px;
                    text-align: center;
                    color: #ffffff;
                }}
                .header h1 {{
                    margin: 0;
                    font-size: 24px;
                    font-weight: 600;
                    letter-spacing: 0.5px;
                }}
                .content {{
                    padding: 40px 30px;
                    line-height: 1.6;
                }}
                .greeting {{
                    font-size: 16px;
                    font-weight: 500;
                    margin-bottom: 20px;
                }}
                .instructions {{
                    color: #555555;
                    font-size: 15px;
                    margin-bottom: 30px;
                }}
                .otp-box {{
                    background-color: #f0f7f7;
                    border: 1px dashed #203a43;
                    border-radius: 8px;
                    padding: 20px;
                    text-align: center;
                    margin: 30px 0;
                }}
                .otp-code {{
                    font-size: 36px;
                    font-weight: 700;
                    letter-spacing: 8px;
                    color: #203a43;
                    margin: 0;
                }}
                .footer {{
                    background-color: #fafbfc;
                    padding: 20px 30px;
                    text-align: center;
                    font-size: 12px;
                    color: #999999;
                    border-top: 1px solid #f0f2f5;
                }}
                .footer a {{
                    color: #203a43;
                    text-decoration: none;
                }}
            </style>
        </head>
        <body>
            <div class="container">
                <div class="header">
                    <h1>MedAssist AI</h1>
                </div>
                <div class="content">
                    <div class="greeting">Welcome to MedAssist AI!</div>
                    <div class="instructions">
                        Thank you for choosing MedAssist AI as your personal health partner. Please verify your email address to activate your account. Use the verification code below:
                    </div>
                    <div class="otp-box">
                        <div class="otp-code">{otp_code}</div>
                    </div>
                    <div class="instructions" style="margin-bottom: 0;">
                        This code is valid for 15 minutes. If you did not register for a MedAssist AI account, please ignore this email.
                    </div>
                </div>
                <div class="footer">
                    &copy; 2026 MedAssist AI. All rights reserved.<br>
                    Secure medical assistance at your fingertips.
                </div>
            </div>
        </body>
        </html>
        """
        await cls.send_email(to_email, subject, html_content)

    @classmethod
    async def send_password_reset(cls, to_email: str, reset_link: str):
        """Send a premium HTML password reset email with the reset link."""
        subject = "Reset Your MedAssist AI Password"
        
        html_content = f"""
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                body {{
                    font-family: 'Helvetica Neue', Helvetica, Arial, sans-serif;
                    background-color: #f6f9fc;
                    color: #333333;
                    margin: 0;
                    padding: 0;
                }}
                .container {{
                    max-width: 500px;
                    margin: 40px auto;
                    background: #ffffff;
                    border-radius: 12px;
                    overflow: hidden;
                    box-shadow: 0 4px 15px rgba(0, 0, 0, 0.05);
                    border: 1px solid #e1e8ed;
                }}
                .header {{
                    background: linear-gradient(135deg, #0f2027, #203a43, #2c5364);
                    padding: 30px;
                    text-align: center;
                    color: #ffffff;
                }}
                .header h1 {{
                    margin: 0;
                    font-size: 24px;
                    font-weight: 600;
                    letter-spacing: 0.5px;
                }}
                .content {{
                    padding: 40px 30px;
                    line-height: 1.6;
                }}
                .greeting {{
                    font-size: 16px;
                    font-weight: 500;
                    margin-bottom: 20px;
                }}
                .instructions {{
                    color: #555555;
                    font-size: 15px;
                    margin-bottom: 30px;
                }}
                .btn-container {{
                    text-align: center;
                    margin: 30px 0;
                }}
                .btn {{
                    background: linear-gradient(135deg, #203a43, #2c5364);
                    color: #ffffff !important;
                    padding: 14px 28px;
                    text-decoration: none;
                    font-weight: 600;
                    border-radius: 6px;
                    display: inline-block;
                    box-shadow: 0 4px 6px rgba(0,0,0,0.1);
                }}
                .footer {{
                    background-color: #fafbfc;
                    padding: 20px 30px;
                    text-align: center;
                    font-size: 12px;
                    color: #999999;
                    border-top: 1px solid #f0f2f5;
                }}
                .footer a {{
                    color: #203a43;
                    text-decoration: none;
                }}
            </style>
        </head>
        <body>
            <div class="container">
                <div class="header">
                    <h1>MedAssist AI</h1>
                </div>
                <div class="content">
                    <div class="greeting">Hello,</div>
                    <div class="instructions">
                        We received a request to reset your password for your MedAssist AI account. Click the button below to choose a new password:
                    </div>
                    <div class="btn-container">
                        <a href="{reset_link}" class="btn">Reset Password</a>
                    </div>
                    <div class="instructions" style="margin-bottom: 0;">
                        This link is valid for 15 minutes. If you did not request a password reset, you can safely ignore this email.
                    </div>
                </div>
                <div class="footer">
                    &copy; 2026 MedAssist AI. All rights reserved.<br>
                    Secure medical assistance at your fingertips.
                </div>
            </div>
        </body>
        </html>
        """
        await cls.send_email(to_email, subject, html_content)
