package sample.org;

import com.github.javafaker.Faker;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitForSelectorState;
import Email.EmailSender;
import org.apache.poi.xssf.usermodel.*;
import java.io.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.io.IOException;

public class Sales_Demo_AdvancedMD {

//	String Appointment = "";

	static String emr_push = "";
	static String Patient_invite_ID = "";
	static String ApptDate_Time = "";
	static String DOB = "10/10/1990";

	@SuppressWarnings("resource")
	public void launchTheSchedulingUrlBookAppointment() throws Exception {

		try {

			File f = new File("C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\Excel_Input_file\\AdvancedMD_SalesDemo.xlsx");
			FileInputStream file = new FileInputStream(f);
			XSSFWorkbook workbook = new XSSFWorkbook(file);
			XSSFSheet PatientCreation = workbook.getSheet("PatientCreation");
			XSSFSheet dash = workbook.getSheet("Dashboard");

			for (int i = 1; i <= 1; i++) {
				try {
					// Generate random names
					Faker faker = new Faker();
					String firstName = faker.name().firstName();
					String lastName = faker.name().firstName();
					String cleaned = firstName.replaceAll(" ", "").replaceAll("[^a-zA-Z]", "");

					System.out.println("Generated Random Name: " + firstName + " " + lastName);

					// Fill Excel cells
					dash.getRow(1).createCell(3).setCellValue(firstName + " " + lastName);
					PatientCreation.getRow(1).createCell(2).setCellValue(firstName.toUpperCase());
					PatientCreation.getRow(1).createCell(3).setCellValue(lastName.toUpperCase());
					PatientCreation.getRow(1).createCell(4).setCellValue(cleaned + "@yopmail.com");
//					PatientCreation.getRow(1).createCell(16).setCellValue(String.valueOf(firstName.charAt(0)));

					// Start Playwright
					try (Playwright playwright = Playwright.create()) {
						Browser browser = playwright.chromium()
								.launch(new BrowserType.LaunchOptions().setHeadless(false));
						Page page = browser.newPage();
						page.navigate("https://demoschedule.yosicare.com/330af3dbb1e2f97e7b7ca3a52cde59bf");

						// Scheduling Steps
						page.locator(
								"input[optval='" + PatientCreation.getRow(1).getCell(0).getStringCellValue() + "']")
								.click();
						page.locator(
								"div.questions_parent.active.last_of_child input[optval='I am looking for an In-Person appointment']")
								.click();
						page.locator("div.questions_parent.active.last_of_child input[optval='Blue Cross Blue Shield']")
								.click();
						page.locator("div.questions_parent.active.last_of_child input[optval='Well-Child Visit']")
								.click();
						page.locator("div.questions_parent.active.last_of_child input[optval='1 - 5 years']").click();
						page.locator(
								"xpath=//p[text()='" + PatientCreation.getRow(1).getCell(1).getStringCellValue() + "']")
								.click();

						Locator leftBlock = page.locator("//div[@class='flex flex-col left_block active']");
						leftBlock.waitFor(new Locator.WaitForOptions().setTimeout(30000));
						String attribute = leftBlock.getAttribute("data-provider_id");

						page.locator(
								"(//*[@id='timeslot_" + attribute + "']//div[@class='flex flex-col slotgroup'])[1]")
								.click();

						// Patient Information
						page.locator("div[class='col-md-6 col-12'] input[name='patient_first_name']").fill(firstName);
						page.locator("div[class='col-md-6 col-12'] input[name='patient_last_name']").fill(lastName);

						PatientCreation.getRow(1).createCell(5).setCellValue(DOB);
						page.locator("//div[@class='col-md-6 col-12']//input[@id='patient_dob']").fill(DOB);

						Thread.sleep(500);
						page.locator(
								"div[class='col-md-6 col-12'] input[name='patient_gender'][aria-labelledby='Female']")
								.click();
						page.locator("div[class='col-md-6 col-12'] input#patient_mobile_phone").fill("9147528040");
						page.locator("div[class='col-md-6 col-12'] input#patient_email").fill(cleaned + "@yopmail.com");
						page.locator("//input[@id='consenttotext']//following-sibling::label").click();
						page.locator("//input[@id='consenttocall']//following-sibling::label").click();
						page.locator("//input[@data-option='N']//following-sibling::label").click();
						page.locator("//p[contains(.,'Yes, I have read and understood the')]//parent::span//parent::div//label").click();

						Thread.sleep(5000);
						Intake_Pages.signature(page);

						page.locator("(//button[contains(.,'Book Appointment')])[3]").click();

						// Provider Logic
						Intake_Pages.handleProviderLogic(page, dash, i);

						// Start Registration
						String linkText = "Start Registration";
						String xpath = "(//a[contains(.,'" + linkText + "')])[1]";
						Locator link = page.locator(xpath);

						if (link.count() > 0 && link.isVisible()) {
							String regLink = link.getAttribute("data-url");
							if (regLink != null && !regLink.isEmpty()) {
								System.out.println("Start Registration Link Found: " + regLink);

								String dateText = page.textContent("div.Heading-module_heading span.d-flex");
								ApptDate_Time = dateText.trim();
								dash.getRow(1).createCell(6).setCellValue(ApptDate_Time);
								System.out.println("Extracted Date: " + dateText.trim());

							} else {
								throw new RuntimeException("The 'data-url' attribute is missing for link: " + linkText);
							}
						} else {
							throw new RuntimeException("Link with text '" + linkText + "' not found on the page.");
						}

					} catch (Exception e) {
//						System.err.println("Exception during Playwright execution: " + e.getMessage());
//						e.printStackTrace();
						throw new Exception("Custom error message: +" + e + "", e);
					}
				} catch (Exception e) {
//					System.err.println("Exception during iteration " + i + ": " + e.getMessage());
//					e.printStackTrace();
					throw new Exception("Custom error message: +" + e + "", e);

				}
			}

			// Write and close workbook after all iterations
			try (FileOutputStream fos = new FileOutputStream(f)) {
				workbook.write(fos);
//			System.out.println("Excel workbook saved after loop completion.");
			} catch (IOException e) {
//			System.err.println("Failed to save Excel workbook: " + e.getMessage());
			} finally {
				workbook.close();
				file.close();
			}
		} catch (Exception e) {
			throw new Exception("Custom error message", e);

		}
	}

	public void Intake_Completion() throws Exception {
		File f = new File("C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\Excel_Input_file\\AdvancedMD_SalesDemo.xlsx");
		FileInputStream file = new FileInputStream(f);
		@SuppressWarnings("resource")
		XSSFWorkbook workbook = new XSSFWorkbook(file);
		XSSFSheet PatientCreation = workbook.getSheet("PatientCreation");

		try (Playwright playwright = Playwright.create()) {
			Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false));
			Page page = browser.newPage();
			page.navigate("https://yopmail.com/");

			String email = PatientCreation.getRow(1).getCell(4).getStringCellValue();

			// Enter email and press Enter
			Locator loginInput = page.locator("#login");
			loginInput.fill(email);
			loginInput.press("Enter");

			// Wait and refresh inbox
			page.waitForTimeout(2000);
			page.locator("#refresh").click();

			// Open the Yosi Customer Support email
			FrameLocator inboxFrame = page.frameLocator("iframe[name='ifinbox']");

			Locator emailButton = inboxFrame.locator("button.lm:has-text('Yosi Customer Support')");
			emailButton.waitFor(new Locator.WaitForOptions().setTimeout(15000));

			emailButton.click();

			// Switch to the email content frame and click the confirmation link
			FrameLocator mailFrame = page.frameLocator("iframe#ifmail");
			Locator confirmLink = mailFrame.locator("a:text('Confirm / Pre-register now')");
			confirmLink.waitFor();
			String registrationUrl = confirmLink.getAttribute("href");

			// Navigate to the registration URL
			page.navigate(registrationUrl);
			Intake_Pages.pageLoader(page);

			Locator lang = page.locator("(//span[@class='select2-selection__arrow'])[1]");
			if (lang.isVisible()) {
				page.locator("(//span[@class='select2-selection__arrow'])[1]").click();
				page.locator("span li[title='English']").click();
			}
			Intake_Pages.pageLoader(page);
			Locator confirmBtn = page.locator("button[data-value='Confirmed']");
			if (confirmBtn.isVisible()) {
				confirmBtn.scrollIntoViewIfNeeded();
				confirmBtn.click();

			}

			Intake_Pages.pageLoader(page);
			Locator startRegBtn = page.locator("button:has-text('Start Registration')");
			if (startRegBtn.count() > 0) {
				startRegBtn.scrollIntoViewIfNeeded();
				startRegBtn.click();

			}

			// Patient Verification

			Intake_Pages.pageLoader(page);
			Intake_Pages.patientVerification(page, PatientCreation.getRow(1).getCell(5).getStringCellValue());

			Intake_Pages.pageLoader(page);
			Intake_Pages.Demographics(page);
			Intake_Pages.CustomPage(page);
			Intake_Pages.Insurance(page);
			Intake_Pages.Gurantor(page);
			Intake_Pages.CareTeam(page);
			Intake_Pages.healthHistoryAuto(page);
			Intake_Pages.CustomPage(page);
			Intake_Pages.Policy(page);
			Intake_Pages.Policy(page);
			Intake_Pages.signature(page);

			page.locator("button[type='submit']").click();

			Thread.sleep(5000);
			Object inviteId = page.evaluate("() => window.trackingParams && trackingParams.inviteId");
			if (inviteId != null) {
				Patient_invite_ID = inviteId.toString();
				System.out.println("Invite ID: " + Patient_invite_ID);
			} else {
				System.out.println("Invite ID not found in trackingParams");
			}

		} catch (Exception e) {
			throw new Exception("Custom error message", e);
		}

	}

	public void Yosi_Dashboard() throws Exception {

		File f = new File("C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\Excel_Input_file\\AdvancedMD_SalesDemo.xlsx");
		FileInputStream file = new FileInputStream(f);
		@SuppressWarnings("resource")
		XSSFWorkbook workbook = new XSSFWorkbook(file);
		XSSFSheet dashBoard = workbook.getSheet("Dashboard");
		XSSFSheet PatientCreation = workbook.getSheet("PatientCreation");

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE, MMM d yyyy", Locale.ENGLISH);
		LocalDate parsedDate = LocalDate.parse(ApptDate_Time, formatter);

		String targetDay = String.valueOf(parsedDate.getDayOfMonth());
		String targetMonth = parsedDate.getMonth().name().substring(0, 1)
				+ parsedDate.getMonth().name().substring(1).toLowerCase();
		String targetYear = String.valueOf(parsedDate.getYear());

		try (Playwright playwright = Playwright.create()) {
			Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false));
			Page page = browser.newPage();
			page.navigate("https://demoportal.yosicare.com/index");

			page.locator("input#email").fill(dashBoard.getRow(1).getCell(0).getStringCellValue());
			page.locator("input#password").fill(dashBoard.getRow(1).getCell(1).getStringCellValue());
			page.locator("input#lgn_sub").click();

			Thread.sleep(10000);

			page.click("#pickdate");

			page.waitForSelector("#ui-datepicker-div",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE));

			while (true) {
				String displayedMonth = page.textContent(".ui-datepicker-month").trim();
				String displayedYear = page.textContent(".ui-datepicker-year").trim();

				if (displayedMonth.equals(targetMonth) && displayedYear.equals(targetYear)) {
					break;
				}
				page.click(".ui-datepicker-next");
				page.waitForTimeout(200); // short delay for transition
			}

			// Step 6: Click the target day
			page.click("a.ui-state-default:has-text('" + targetDay + "')");

			Locator providerRow = page.locator("tr.info.group-by",
					new Page.LocatorOptions().setHasText(dashBoard.getRow(1).getCell(4).getStringCellValue()));
			providerRow.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

			if (providerRow.count() > 0) {
				Locator chevron = providerRow.locator(".glyphicon-chevron-down:visible");
				if (chevron.count() > 0) {
					chevron.first().click();
					page.waitForTimeout(500);
				}
			} else {
				System.out
						.println("Provider Group" + dashBoard.getRow(1).getCell(4).getStringCellValue() + "not found");
				throw new Exception(
						"&#10060; Provider Group" + dashBoard.getRow(1).getCell(4).getStringCellValue() + "not found");
			}

			Locator patientRow = page.locator("tr",
					new Page.LocatorOptions().setHasText(dashBoard.getRow(1).getCell(3).getStringCellValue()));
			if (patientRow.count() == 0) {
				return;
			}
			Locator nameCardContainer = patientRow.locator("div.appt_name_container",
					new Locator.LocatorOptions().setHasText(dashBoard.getRow(1).getCell(3).getStringCellValue()));

			if (nameCardContainer.count() > 0) {
				nameCardContainer.first().scrollIntoViewIfNeeded();
				nameCardContainer.click(); // Hover over container to reveal placard
				page.waitForTimeout(500); // allow animation to complete
			} else {
				System.out.println("Name card container not found");
				throw new Exception("&#10060; Name card container not found");
			}
			Locator reminderBtn = patientRow.locator(
					"a[data-pname='" + dashBoard.getRow(1).getCell(3).getStringCellValue().toUpperCase() + "']");

			if (reminderBtn.count() > 0) {
				reminderBtn.first().click();
			} else {
				System.out.println("Reminder button not found for "
						+ dashBoard.getRow(1).getCell(3).getStringCellValue().toUpperCase());
				throw new Exception("&#10060; Name card container not found"
						+ dashBoard.getRow(1).getCell(3).getStringCellValue().toUpperCase());
			}

			try {
				// Wait for modal to appear
				Locator modal = page.locator("div#message_history_modal div.modal-xl div.modal-content");
				modal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

				// Click "Send email" button
				Locator sendEmailBtn = page.locator("#send_email_btn");
				if (sendEmailBtn.isVisible()) {
					sendEmailBtn.click();

					// Wait for confirmation modal to appear
					Locator successModal = page.locator("div#reminder_modal div.modal-dialog div.modal-content");
					successModal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

					// Get the success message
					Locator successMessage = successModal.locator("h3#res_message.res_msg");
					String messageText = successMessage.innerText();

					if (messageText.contains("Reminder has been sent successfully")) {
						System.out.println("✅ Email confirmation received: " + messageText);
					} else {

						System.out.println("❌ Unexpected message: " + messageText);

						throw new Exception("&#10060; Unexpected message received: " + messageText);
					}

					// Optional: Click close button if needed
					Locator closeBtn = successModal.locator("button.reminderListReload");
					if (closeBtn.isVisible()) {
						closeBtn.click();
					}

				} else {
					System.out.println("❌ Send Email button not found or not visible");
					throw new Exception("&#10060; Send Email button not found or not visible");

				}

				// Optional small wait for message to process and appear in history
				page.waitForTimeout(1000);

				// Click "Send text" button
				Locator sendTextBtn = modal.locator("#send_text_btn");
				if (sendTextBtn.isVisible()) {
					sendTextBtn.click();
					// Wait for confirmation modal to appear
					Locator successModal = page.locator("div#reminder_modal div.modal-dialog div.modal-content");
					successModal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

					// Get the success message
					Locator successMessage = successModal.locator("h3#res_message.res_msg");
					String messageText = successMessage.innerText();

					if (messageText.contains("Reminder has been sent successfully")) {
						System.out.println("✅ Text confirmation received: " + messageText);
					} else {
						System.out.println("❌ Unexpected message: " + messageText);
						throw new Exception("&#10060; Unexpected message received: " + messageText);
					}

					// Optional: Click close button if needed
					Locator closeBtn = successModal.locator("button.reminderListReload");
					if (closeBtn.isVisible()) {
						closeBtn.click();
					}

				} else {
					System.out.println("❌ Send Text button not visible");
					throw new Exception("&#10060; Send Text button not found or not visible");
				}

			} catch (Exception e) {
				System.err.println("❌ Error during modal interaction: " + e.getMessage());
				e.printStackTrace();
			}

			page.locator("div[class='col-lg-7 text-right'] [type='button'][aria-label='Close']").click();

			// Search Funvtions:
			page.locator("#patient_name").fill(PatientCreation.getRow(1).getCell(2).getStringCellValue().toLowerCase());
			Locator locator = page.locator("#patient_name");

			Response response = page.waitForResponse(
					responseObj -> responseObj.url().contains("patients") && responseObj.status() == 200, () -> {
						locator.press("Enter");
					});
			System.out.println("Status Code: " + response.status());
			System.out.println("Response Body: " + response.text());

			// Survey
			Locator surveyIcon = page.locator("tr:has(div.appt_namecard_box:has-text('"
					+ dashBoard.getRow(1).getCell(3).getStringCellValue().toUpperCase() + "')) img.survey.survey-btn");
			surveyIcon.click();

//			System.out.println(Successmsg);
			page.locator("[class='survey_yes stus_yn']").click();

			page.navigate("https://yopmail.com/");

			String email = PatientCreation.getRow(1).getCell(4).getStringCellValue();

			// Enter email and press Enter
			Locator loginInput = page.locator("#login");
			loginInput.fill(email);
			loginInput.press("Enter");

			// Wait and refresh inbox
			page.waitForTimeout(2000);
			page.locator("#refresh").click();

			// Open the Yosi Customer Support email
			FrameLocator inboxFrame = page.frameLocator("iframe[name='ifinbox']");

			Locator emailButton = inboxFrame.locator("button.lm:has-text('Post Visit Feedback')");
			emailButton.first().waitFor(new Locator.WaitForOptions().setTimeout(15000));

			emailButton.first().click();

			// Switch to the email content frame and click the confirmation link
			FrameLocator mailFrame = page.frameLocator("iframe#ifmail");
			Locator confirmLink = mailFrame.locator("a:text('Get Started')");
			confirmLink.waitFor();
			String registrationUrl = confirmLink.getAttribute("href");

			// Navigate to the registration URL
			page.navigate(registrationUrl);
			Intake_Pages.pageLoader(page);

			page.locator("#start_survey").click();
			// 1. Wait and click the 1-star rating
			page.locator("div.rating1 span[data-value='1']").click();

			// Click "Next"
			page.locator("a#nextBtn").click();

			// 2. Click scale 1
			page.locator("ul li.scale input[value='1'] + label").click();

			// Click "Next"
			page.locator("a#nextBtn").click();

			// 3. Enter bad experience comment
			page.locator("textarea.textarea").fill("My Overall Experience Was Bad!!!");

			// Click "Next"
			page.locator("a#nextBtn").click();

			// 5. Get thank-you text
			String thankYouMessage = page.locator("h2#thanks_msg1").innerText();
			if (thankYouMessage.equals("Thank you")) {
				System.out.println("Survey Submitted: " + thankYouMessage);
			} else {
				throw new Exception(thankYouMessage);
			}

		} catch (Exception e) {
			throw new Exception("Custom error message", e);
		}

	}

	public void Emr_Push_Results() throws Exception {

		try {

			String hostaddress = "yosi-demo-cluster.cluster-cwsxzfwy57we.us-west-2.rds.amazonaws.com";
			String username = "anbarasan.v";
			String password = "1yVWoKQ89c&jUqEg";

			Connection con = DriverManager.getConnection("jdbc:mysql://" + hostaddress + "", "" + username + "",
					"" + password + "");
			Statement statement = con.createStatement();
			String rs = "SELECT * FROM yosi_tracking.`emr_push_results` WHERE invite_id='" + Patient_invite_ID + "'AND yosi_checkin_id IS NOT NULL";

			ResultSet emr_result = statement.executeQuery(rs);
			if (emr_result.next()) {
				emr_push = emr_result.getString("results");
				System.out.println("Result: " + emr_push);
			} else {
				System.out.println("No matching patient found.");
			}
		} catch (Exception e) {
			throw new Exception("Custom error message", e);
		}

	}

	public static String extractRootCause(Throwable e) {
		Throwable root = e;
		while (root.getCause() != null) {
			root = root.getCause();
		}

		StringBuilder result = new StringBuilder();

//		result.append("/n");
		// Add root cause message
		result.append("&#128205; <b>Root Cause:</b>").append(escapeHtml(root.toString())).append("<br> <br>");

		// Try to find the failing line from your application code
		boolean found = false;
		for (StackTraceElement element : root.getStackTrace()) {
			if (element.getClassName().startsWith("sample.org")) { // Adjust to your base package
				result.append("&#128205; <b>Failing Line:</b> <code>").append(escapeHtml(element.toString()))
						.append("</code>");
				found = true;
				break;
			}
		}

		if (!found) {
			result.append("&#128205; <b>Failing Line:</b> <i>Could not determine source from stack trace.</i>");
		}

		return result.toString();
	}

	public static String escapeHtml(String input) {
		if (input == null)
			return "";
		return input.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&#39;");
	}

	@SuppressWarnings("static-access")
	public static void main(String[] args) throws Exception {
		
		String[] emails1 = { "qateam@yosicare.com", "dev@yosicare.com", "devops@yosicare.com", "prabu.n@yosicare.com",
				"uday@yosicare.com", "vijay@yosicare.com", "ila@yosicare.com", "alexandra.charnas@yosicare.com",
				"loriryan@yosicare.com", "abhinavsridhar@yosicare.com","hari@yosicare.com","mattheworder@yosicare.com","patrickhorne@yosicare.com", };

//		String[] emails1 = { "anbarasan.v@yosicare.com" };

		try {
			Sales_Demo_AdvancedMD test = new Sales_Demo_AdvancedMD();
			Intake_Pages test1 = new Intake_Pages();

			test.launchTheSchedulingUrlBookAppointment();
			test.Intake_Completion();
			test.Yosi_Dashboard();
			test.Emr_Push_Results();
			test1.validateStatuses(test.emr_push);
			String validationSummary = test1.validateStatuses(test.emr_push);
//			String driveLink = Drive_EMR.uploadToGoogleDrive("EMR_Push_Results.txt", validationSummary);

			// Send success email
			EmailSender.sendAdhocEmail(emails1, "SALES DEMO - AdvancedMD AUTOMATION SCRIPT - SUCCESS",
					"""
																				<table cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;min-width:300px;font-family:sans-serif;border:1px solid #ddd;">
																				  <tbody>
																				    <tr>
																				      <td style="padding:20px">
																				       <div style="font-size:15px;color:#333;"><font face="georgia, serif">
																				         <p><strong>Dear Team,</strong></p>


														<div><p>We’re pleased to report that the Sales Demo – AdvancedMD Automation Regression Script has completed successfully.</p></div>
																				          <hr style="border:none;border-top:1px solid #eee;margin:15px 0;">

																				          <ul style="padding-left:20px;">
																				            <p><span style="color:Blue;">&#9989; Booking an Appointment via Scheduling</span></p>
																				            <p><span style="color:Blue;">&#9989; Intake</span></p>
																				            <p><span style="color:Blue;">&#9989; Dashboard</span></p>
																				             <p><span style="color:Blue;">&#9989; Survey</span></p>
																				             <p><span style="color:Blue;">&#9989; EMR Push Summary</span></p>
																				          </ul>

																				         <div style="margin-top:20px;">
						

																				          <br>
																				          <div style="text-align:center;color:#555;">Thank you!</div>
																				          <br>
																				          <table style="font-family:&quot;Times New Roman&quot;;min-width:200px"><tbody><tr><td><div style="font-family:verdana;color:rgb(0,142,159);font-weight:700;padding:0px;font-size:16px">Anbarasan V</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);font-weight:700;padding:0px;font-size:12px">Test Engineer</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);padding:0px;font-size:12px;margin-bottom:5px">Quality Assurance Team</div></td></tr><tr style="margin:10px 0px"><td><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1_V8O5MgyR0WglYiz_KKX9wOAsZE_N3QY=w1920-h912-iv1" width="15" height="15" style="display:block;margin-top: 2px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px">+91 8148512742</p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1I7a0gDUEXWrOTMrHWYUgWmiaWwE_mX5b=w1920-h912-iv1" width="15" height="10" style="display:block;margin-top: 4px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="mailto:anbarasan.v@yosicare.com" target="_blank">anbarasan.v@yosicare.com</a></p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1w_RZdG7gMh-a6quEig2NKepIcPKsGota=w1920-h912-iv1" width="15" height="12" style="display:block;margin-top: 3px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="https://www.yosi.health/">www.yosi.health</a></p></div></td></tr><tr><td><div style="display:flex"><div><p dir="ltr" style="line-height:1.38;margin-top:0pt;margin-bottom:0pt"><span style="font-size:10pt;color:rgb(0,0,0);background-color:transparent;vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden;width:116px;height:47px"><img src="https://lh5.googleusercontent.com/KnRc381l5GqYdTgFTmdmTrDzJQiqamA50CCBMVPZ_vorOUD6GfaAlp7DqGQ811nzkVwr-3OZ8CGNGdh0MfE-zYBPrkn75WZN4EgEfIJNVd1q0HBhVts1mMx3Dxh3g2YgLrpkXJj1xG1r9CHMDmXRn3Y" width="116" height="47" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></span></span></p></div><div dir="ltr" style="margin:16px 16px 0pt;width:max-content"><span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.facebook.com/YosiHealth/" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.facebook.com/YosiHealth/&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw0HSGBMRV46-c6gQy8dI4H5"><img src="https://lh4.googleusercontent.com/fPp4Z1M5k18FrPxb_brvuhgJZq27sxhwNqLEXcMfxvSScMOuIqWVwmoVqfMte07xD61m9-mtQ8hS0lWui6n7LQWCY6vcrXXKfU26rpsik3j_tC0B2Ci1gAUvZ8GHgoia-syw7gSogKD3o1bSSGjPy1g" width="18" height="18" alt=" Facebook" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.linkedin.com/company/yosihealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.linkedin.com/company/yosihealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw1X5fPok9HE6ED6fWZ1iUGO"><img src="https://lh4.googleusercontent.com/zVPAaamawc5C4MnSVTzirYus-dBd4BmCLRN0qtbbsAz-6kHmLTvhNseUDgHSFmQwgLx-vJm_0yrCXzRCMu-eERkk6MNCm09WH9pryaXb5feMa-7_vFB2ZRgEL4FPG-Qpz20d3pw43_2nnUg2nPt9kqM" width="18" height="18" alt=" LinkedIn" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://twitter.com/YosiHealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://twitter.com/YosiHealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw00smuMqNdpGzs2oCQa0ap2"><img alt="Twitter" src="https://lh6.googleusercontent.com/XXCInbHIsIhht3FL6KbDLw16pQh2vPVkcUxKC68odsKfPB4B213BzH5p8X3itgn5eao8ISx0CqgGucXH4Z_62-Dd75HDE6XGDQ77DIcB-t2W5PR-nz1B8hFwjwpWXxM9GRH-SQNyPJ94W8ubQXES0tA" width="18" height="18" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span></div></div></td></tr></tbody></table>
																				        </div>
																				      </td>
																				    </tr>
																				  </tbody>
																				</table>
																				"""
							.formatted(validationSummary),
					null);

		} catch (Exception e) {
			String rootIssue = extractRootCause(e);
			EmailSender.sendAdhocEmail(emails1, "SALES DEMO - AdvancedMD AUTOMATION SCRIPT - FAILURE",
					"""
							<table cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;min-width:300px;font-family:sans-serif;border:1px solid #ddd">
							  <tbody>
							    <tr>
							      <td style="padding:20px">
							        <div style="font-size:15px;color:#333;">
							          <p><strong>Dear Team,</strong></p>

							          <h2 style="text-align:center;color:#d32f2f;margin-top:20px;">&#128680; Automation Alert:</h2>

							          <div><p>The Sales Demo – AdvancedMD Regression Script has failed during execution.</p></div>

							          <div style="margin:15px 0;padding:10px;background:#fbe9e7;border-left:5px solid #d32f2f;color:#c62828;font-family:monospace;font-size:13px;white-space:pre-wrap;">
							            %s
							          </div>

							          <p style="text-align:center;color:#555;">Please check the logs for the full stack trace.</p>

							          <br>
							   <table style="font-family:&quot;Times New Roman&quot;;min-width:200px"><tbody><tr><td><div style="font-family:verdana;color:rgb(0,142,159);font-weight:700;padding:0px;font-size:16px">Anbarasan V</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);font-weight:700;padding:0px;font-size:12px">Test Engineer</div></td></tr><tr><td><div style="font-family:verdana;color:rgb(136,136,136);padding:0px;font-size:12px;margin-bottom:5px">Quality Assurance Team</div></td></tr><tr style="margin:10px 0px"><td><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1_V8O5MgyR0WglYiz_KKX9wOAsZE_N3QY=w1920-h912-iv1" width="15" height="15" style="display:block;margin-top: 2px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px">+91 8148512742</p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1I7a0gDUEXWrOTMrHWYUgWmiaWwE_mX5b=w1920-h912-iv1" width="15" height="10" style="display:block;margin-top: 4px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="mailto:anbarasan.v@yosicare.com" target="_blank">anbarasan.v@yosicare.com</a></p></div><div style="display:flex;margin:2px 0px"><img src="https://lh3.google.com/u/0/d/1w_RZdG7gMh-a6quEig2NKepIcPKsGota=w1920-h912-iv1" width="15" height="12" style="display:block;margin-top: 3px;" class="CToWUd" data-bit="iit"><p style="font-family:verdana;color:rgb(51,51,51);padding:0px;font-size:12px;margin:0px 0px 0px 8px"><a href="https://www.yosi.health/">www.yosi.health</a></p></div></td></tr><tr><td><div style="display:flex"><div><p dir="ltr" style="line-height:1.38;margin-top:0pt;margin-bottom:0pt"><span style="font-size:10pt;color:rgb(0,0,0);background-color:transparent;vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden;width:116px;height:47px"><img src="https://lh5.googleusercontent.com/KnRc381l5GqYdTgFTmdmTrDzJQiqamA50CCBMVPZ_vorOUD6GfaAlp7DqGQ811nzkVwr-3OZ8CGNGdh0MfE-zYBPrkn75WZN4EgEfIJNVd1q0HBhVts1mMx3Dxh3g2YgLrpkXJj1xG1r9CHMDmXRn3Y" width="116" height="47" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></span></span></p></div><div dir="ltr" style="margin:16px 16px 0pt;width:max-content"><span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.facebook.com/YosiHealth/" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.facebook.com/YosiHealth/&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw0HSGBMRV46-c6gQy8dI4H5"><img src="https://lh4.googleusercontent.com/fPp4Z1M5k18FrPxb_brvuhgJZq27sxhwNqLEXcMfxvSScMOuIqWVwmoVqfMte07xD61m9-mtQ8hS0lWui6n7LQWCY6vcrXXKfU26rpsik3j_tC0B2Ci1gAUvZ8GHgoia-syw7gSogKD3o1bSSGjPy1g" width="18" height="18" alt=" Facebook" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://www.linkedin.com/company/yosihealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://www.linkedin.com/company/yosihealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw1X5fPok9HE6ED6fWZ1iUGO"><img src="https://lh4.googleusercontent.com/zVPAaamawc5C4MnSVTzirYus-dBd4BmCLRN0qtbbsAz-6kHmLTvhNseUDgHSFmQwgLx-vJm_0yrCXzRCMu-eERkk6MNCm09WH9pryaXb5feMa-7_vFB2ZRgEL4FPG-Qpz20d3pw43_2nnUg2nPt9kqM" width="18" height="18" alt=" LinkedIn" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span>&nbsp;<span style="background-color:transparent;font-size:4pt;color:rgb(0,0,0);vertical-align:baseline"><span style="border:none;display:inline-block;overflow:hidden"><a href="https://twitter.com/YosiHealth" style="color:rgb(17,85,204)" target="_blank" data-saferedirecturl="https://www.google.com/url?q=https://twitter.com/YosiHealth&amp;source=gmail&amp;ust=1734693846117000&amp;usg=AOvVaw00smuMqNdpGzs2oCQa0ap2"><img alt="Twitter" src="https://lh6.googleusercontent.com/XXCInbHIsIhht3FL6KbDLw16pQh2vPVkcUxKC68odsKfPB4B213BzH5p8X3itgn5eao8ISx0CqgGucXH4Z_62-Dd75HDE6XGDQ77DIcB-t2W5PR-nz1B8hFwjwpWXxM9GRH-SQNyPJ94W8ubQXES0tA" width="18" height="18" style="margin-left:0px;margin-top:0px" crossorigin="" class="CToWUd" data-bit="iit"></a></span></span></div></div></td></tr></tbody></table>

							        </div>
							      </td>
							    </tr>
							  </tbody>
							</table>
							"""
							.formatted(rootIssue),
					null);

			e.printStackTrace();
			System.exit(1);
		}
	}
}
//<p><strong>EMR Push Validation Summary:</strong></p>
//<div style="white-space:pre-wrap;font-family:monospace;font-size:13px;color:green;border:1px solid #c8e6c9;padding:10px;background:#f1f8e9;">
//  %s
//</div>
//</div>

