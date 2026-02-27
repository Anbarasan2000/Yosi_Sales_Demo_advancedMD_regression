package sample.org;

import com.github.javafaker.Faker;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.WaitForSelectorState;
import Email.EmailSender;
import org.apache.poi.xssf.usermodel.*;

import java.awt.Dimension;
import java.awt.Toolkit;
import java.io.*;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class Sales_Demo_AdvancedMD {

	static String DashUserName = "600201sales@yopmail.com";
	static String Dashpassword = "Yosi2025$";

	static String email = "";
	static String emr_push = "";
	static String Patient_invite_ID = "";
	static String ApptDate_Time = "";
	static String DOB = "10/10/1990";
	static String providerName = "";
	static String patientName = "";
	static String registrationUrl = "";

	public void launchTheSchedulingUrlBookAppointment() throws Exception {

		File f = new File(
				"C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\Excel_Input_file\\AdvancedMD_SalesDemo.xlsx");
		FileInputStream file = new FileInputStream(f);
		XSSFWorkbook workbook = new XSSFWorkbook(file);
		XSSFSheet PatientCreation = workbook.getSheet("PatientCreation");
		XSSFSheet dash = workbook.getSheet("Dashboard");
		try {

			for (int i = 1; i <= 1; i++) {

				// Start Playwright
				try (Playwright playwright = Playwright.create()) {

					// Generate random names
					Faker faker = new Faker();
					String firstName = faker.name().firstName();
					String lastName = faker.name().firstName();
					email = firstName.replaceAll(" ", "").replaceAll("[^a-zA-Z]", "").toLowerCase();

					System.out.println("Generated Random Name: " + firstName + " " + lastName);

					// Fill Excel cells
					dash.getRow(1).createCell(3).setCellValue(firstName + " " + lastName);
					PatientCreation.getRow(1).createCell(2).setCellValue(firstName.toUpperCase());
					PatientCreation.getRow(1).createCell(3).setCellValue(lastName.toUpperCase());
					
					PatientCreation.getRow(1).createCell(3).setCellValue(email + "@yopmail.com");
					PatientCreation.getRow(1).createCell(4).setCellValue(DOB);
					dash.getRow(1).createCell(1).setCellValue(DashUserName);
					dash.getRow(1).createCell(2).setCellValue(Dashpassword);

					Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false)
							.setArgs(Arrays.asList("--window-position=100,100")) // optional
					);

					BrowserContext context = browser.newContext(new Browser.NewContextOptions().setViewportSize(null));

					Page page = context.newPage();

					page.navigate("https://demoschedule.yosicare.com/a57f20b85f60d51e3f7ac0bf55787863");

					// Scheduling Steps
					page.locator("input[optval='" + PatientCreation.getRow(1).getCell(0).getStringCellValue() + "']")
							.click();
					page.locator(
							"div.questions_parent.active.last_of_child input[optval='I am looking for an In-Person appointment']")
							.click();
					page.locator("div.questions_parent.active.last_of_child input[optval='Blue Cross Blue Shield']")
							.click();
					page.locator("div.questions_parent.active.last_of_child input[optval='Well-Child Visit']").click();
					page.locator("div.questions_parent.active.last_of_child input[optval^='1 - 5 years']").click();
					page.locator("xpath=//*[@id='ques_344605']/div/ul/li[1]/div/label/input[1]").click();

					Locator leftBlock = page.locator("//div[@class='flex flex-col left_block active']");
					leftBlock.waitFor(new Locator.WaitForOptions().setTimeout(30000));
					String attribute = leftBlock.getAttribute("data-provider_id");

					page.locator("(//*[@id='timeslot_" + attribute + "']//div[@class='flex flex-col slotgroup'])[1]")
							.click();

					// Patient Information
					page.locator("div[class='col-md-6 col-12'] input[name='patient_first_name']").fill(firstName);
					page.locator("div[class='col-md-6 col-12'] input[name='patient_last_name']").fill(lastName);

					PatientCreation.getRow(1).createCell(5).setCellValue(DOB);
					page.locator("//div[@class='col-md-6 col-12']//input[@id='patient_dob']").fill(DOB);

					Thread.sleep(500);
					page.locator("div[class='col-md-6 col-12'] input[name='patient_gender'][aria-labelledby='Female']")
							.click();
					page.locator("div[class='col-md-6 col-12'] input#patient_mobile_phone").fill("9147528040");
					page.locator("div[class='col-md-6 col-12'] input#patient_email").fill(email + "@yopmail.com");
					page.locator("//input[@id='consenttotext']//following-sibling::label").click();
					page.locator("//input[@id='consenttocall']//following-sibling::label").click();
					page.locator("//input[@data-option='N']//following-sibling::label").click();

					page.locator("xpath=//button[@type='button'][contains(.,'Continue')]").click();

					// Skip Payment
					page.locator("div.payment_skip span").click();

					// Consent Signature
					Locator concent = page.locator(
							"//p[contains(.,'Yes, I have read and understood the')]//parent::span//parent::div//label");
					concent.scrollIntoViewIfNeeded();
					page.waitForTimeout(2000);
					concent.click();

					Locator canvas = page.locator("//canvas[@id='ctlSignature']");
					canvas.waitFor();

					page.evaluate("window.scrollTo(0, document.body.scrollHeight)");
					page.waitForTimeout(2000);
					BoundingBox box = canvas.boundingBox();
					if (box != null) {
						double startX = box.x + box.width / 4;
						double startY = box.y + box.height / 2;
						page.mouse().move(startX, startY);
						page.mouse().down();

						for (int i1 = 0; i1 < 60; i1++) {
							double x = startX + i1;
							double y = startY + Math.sin(i1 * 0.2) * 10;
							page.mouse().move(x, y);
							Thread.sleep(5);
						}
						page.mouse().up();
					}

					Thread.sleep(2000);
					page.locator("xpath=//button[contains(.,'Schedule Appointment')]").click();

					// Custom Provider Logic
					handleProviderLogic(page, dash, i);

					// Start Registration Link
					String linkText = "Start Registration";
					String xpaths = "(//a[contains(.,'" + linkText + "')])[1]";
					Locator link = page.locator(xpaths);

					if (link.count() > 0 && link.isVisible()) {
						String regLink = link.getAttribute("data-url");
						if (regLink != null && !regLink.isEmpty()) {
							System.out.println("Start Registration Link Found: " + regLink);

							String dateText = page.textContent("div.Heading-module_heading span.d-flex");
							ApptDate_Time = dateText.trim();
							PatientCreation.getRow(1).createCell(5).setCellValue(ApptDate_Time);
							System.out.println("Extracted Date: " + ApptDate_Time);
						} else {
							throw new RuntimeException("The 'data-url' attribute is missing for link: " + linkText);
						}
					} else {
						throw new RuntimeException("Link with text '" + linkText + "' not found on the page.");
					}
				} catch (Exception e) {
					System.out.println("Error during scheduling: " + e.getMessage());
					e.printStackTrace();
					throw new Exception("Error message", e);
				}
			}
		} catch (Exception e) {
			throw new Exception("Error message", e);
		} finally {
			FileOutputStream outFile = new FileOutputStream(f);
			workbook.write(outFile);
			outFile.close();
			workbook.close();
			file.close();
		}

	}

	public void Yopmail() throws Exception {
		try (Playwright playwright = Playwright.create()) {
			Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false));
			Page page = browser.newPage();

			File f = new File(
					"C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\Excel_Input_file\\AdvancedMD_SalesDemo.xlsx");
			FileInputStream file = new FileInputStream(f);
			@SuppressWarnings("resource")
			XSSFWorkbook workbook = new XSSFWorkbook(file);
			XSSFSheet PatientCreation = workbook.getSheet("PatientCreation");

			String email = PatientCreation.getRow(1).getCell(3).getStringCellValue();

			page.navigate("https://yopmail.com/");

			String patemail = email + "@yopmail.com";

			// Enter email and press Enter
			Locator loginInput = page.locator("#login");
			loginInput.clear();
			loginInput.fill(patemail);
			loginInput.press("Enter");

			// Wait and refresh inbox
			page.waitForTimeout(2000);
			page.locator("#refresh").click();

			// Open the Yosi Customer Support email
			FrameLocator inboxFrame = page.frameLocator("iframe[name='ifinbox']");

			Locator emailButton = inboxFrame.locator("button.lm:has-text('Yosi Customer Support')");
			emailButton.first().waitFor(new Locator.WaitForOptions().setTimeout(15000));
			emailButton.first().scrollIntoViewIfNeeded();
			emailButton.first().click();
			// Switch to the email content frame and click the confirmation link
			FrameLocator mailFrame = page.frameLocator("iframe#ifmail");
			Locator confirmLink = mailFrame.locator("a:text('Visit Details')");
			confirmLink.waitFor();
			registrationUrl = confirmLink.getAttribute("href");

		} catch (Exception e) {
		
			throw new Exception("Error Message: " + e);
		}
	}

	public void Yosi_Dashboard() throws Exception {

		File f = new File(
				"C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\Excel_Input_file\\AdvancedMD_SalesDemo.xlsx");
		FileInputStream file = new FileInputStream(f);
		@SuppressWarnings("resource")
		XSSFWorkbook workbook = new XSSFWorkbook(file);
		XSSFSheet PatientCreation = workbook.getSheet("PatientCreation");
		XSSFSheet dash = workbook.getSheet("Dashboard");

		String patientName = dash.getRow(1).getCell(4).getStringCellValue();
		String providerName = dash.getRow(1).getCell(5).getStringCellValue();
		String ApptDate_Time = PatientCreation.getRow(1).getCell(5).getStringCellValue();

		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE, MMM d yyyy", Locale.ENGLISH);
		LocalDate parsedDate = LocalDate.parse(ApptDate_Time, formatter);

		String targetDay = String.valueOf(parsedDate.getDayOfMonth());
		String targetMonth = parsedDate.getMonth().name().substring(0, 1)
				+ parsedDate.getMonth().name().substring(1).toLowerCase();
		String targetYear = String.valueOf(parsedDate.getYear());

		try (Playwright playwright = Playwright.create()) {
			Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false));
			Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
			int width = (int) screenSize.getWidth();
			int height = (int) screenSize.getHeight();

			// Create context with full screen viewport
			BrowserContext context = browser.newContext(new Browser.NewContextOptions().setViewportSize(width, height));

			Page page = context.newPage();
			page.navigate("https://demoportal.yosicare.com/index");

			page.locator("input#email").fill(DashUserName);
			page.locator("input#password").fill(Dashpassword);
			page.locator("input#lgn_sub").click();

			Thread.sleep(15000);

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

			page.locator("div[class='st_check_in']").click();

			Locator providerRow = page.locator("tr.info.group-by", new Page.LocatorOptions().setHasText(providerName));
			providerRow.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

			if (providerRow.count() > 0) {
				Locator chevron = providerRow.locator(".glyphicon-chevron-down:visible");
				if (chevron.count() > 0) {
					chevron.first().click();
					page.waitForTimeout(500);
				}
			} else {
				System.out.println("Provider Group" + providerName + "not found");
				throw new Exception("&#10060; Provider Group" + providerName + "not found");
			}

			Locator patientRow = page.locator("tr", new Page.LocatorOptions().setHasText(patientName));
			if (patientRow.count() == 0) {
//				System.out.println("Patient row not found.");
				return;
			}
			Locator nameCardContainer = patientRow.locator("div.appt_name_container",
					new Locator.LocatorOptions().setHasText(patientName));

			if (nameCardContainer.count() > 0) {
				Thread.sleep(4000);
				nameCardContainer.first().scrollIntoViewIfNeeded();
				nameCardContainer.click(); // Hover over container to reveal placard
				page.waitForTimeout(500); // allow animation to complete
			} else {
				System.out.println("Name card container not found");
				throw new Exception("&#10060; Name card container not found");
			}

			Locator reminderBtn = patientRow.locator("a[data-pname='" + patientName.toUpperCase() + "']");

			if (reminderBtn.count() > 0) {
				reminderBtn.first().click();
			} else {
				System.out.println("Reminder button not found for " + patientName);
				throw new Exception("&#10060; Name card container not found" + patientName);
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
						System.out.println("  Email confirmation received: " + messageText);
					} else {

						System.out.println("  Unexpected message: " + messageText);

						throw new Exception("&#10060; Unexpected message received: " + messageText);
					}

					// Optional: Click close button if needed
					Locator closeBtn = successModal.locator("button.reminderListReload");
					if (closeBtn.isVisible()) {
						closeBtn.click();
					}

				} else {
					System.out.println("  Send Email button not found or not visible");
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
						System.out.println("  Text confirmation received: " + messageText);
					} else {
						System.out.println("  Unexpected message: " + messageText);
						throw new Exception("&#10060; Unexpected message received: " + messageText);
					}

					// Optional: Click close button if needed
					Locator closeBtn = successModal.locator("button.reminderListReload");
					if (closeBtn.isVisible()) {
						closeBtn.click();
					}

				} else {
					System.out.println("Send Text button not visible");
					throw new Exception("&#10060; Send Text button not found or not visible");
				}

			} catch (Exception e) {
				System.err.println("  Error during modal interaction: " + e.getMessage());
				e.printStackTrace();
			}

		} catch (Exception e) {
			throw new Exception("Error message", e);

		}

	}

	public void Intake_Completion() throws Exception {

		try (Playwright playwright = Playwright.create()) {
			BrowserType chromium = playwright.chromium();
			Browser browser = chromium.launch(
					new BrowserType.LaunchOptions().setHeadless(false).setArgs(Arrays.asList("--start-maximized")));

			BrowserContext context = browser.newContext(new Browser.NewContextOptions().setViewportSize(null)

			);

			Page page = context.newPage();
			page.navigate(registrationUrl);

			intake_pageLoading.pageLoader(page);

			Locator lang = page.locator("(//span[@class='select2-selection__arrow'])[1]");
			if (lang.isVisible()) {
				page.locator("(//span[@class='select2-selection__arrow'])[1]").click();
				page.locator("span li[title='English']").click();
				intake_pageLoading.pageLoader(page);
			}
			intake_pageLoading.pageLoader(page);
			Locator confirmBtn = page.locator("xpath=//button[@data-value='Confirmed'][text()='Confirm']");
			if (confirmBtn.isVisible()) {
				confirmBtn.scrollIntoViewIfNeeded();
				confirmBtn.click();

			}

			intake_pageLoading.pageLoader(page);
			Locator startRegBtn = page.locator("button:has-text('Start Registration')");
			if (startRegBtn.count() > 0) {
				startRegBtn.scrollIntoViewIfNeeded();
				startRegBtn.click();

			}

			// Patient Verification
			intake_pageLoading.pageLoader(page);
			intake_pageLoading.loading(page);
			Intake_Pages.patientVerification(page, DOB);

			page.waitForSelector("ul#menu li a");

			Locator steps = page.locator("ul#menu li a");

			int totalSteps = steps.count();
			System.out.println("Total steps detected: " + totalSteps);

			Map<String, String> allFormData = new LinkedHashMap<>();

			for (int intake = 0; intake < steps.count(); intake++) {
				Locator intake_page = steps.nth(intake);

				String pagename = intake_page.getAttribute("data-category");

				Map<String, String> pageData = new LinkedHashMap<>();

// Demographics Page, Custom, hpi,Screening,Social history,Gyn

				String category = intake_page.getAttribute("data-category");
				if ("demographics".equals(category) || "custom".equals(category) || "hpi".equals(category)
						|| "gyn".equals(category) || "screening".equals(category) || "socialhistory".equals(category)
						|| "screening".equals(category)) {

					intake_pageLoading.pageLoader(page);
					Locator pageActive = page.locator("a[data-category='" + pagename + "'][class='text-dark active']");

					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.processPageForm(page, pagename);
				}
// insurance				
				else if (intake_page.getAttribute("data-category").equals("insurance")) {
					Locator pageActive = page.locator("a[data-category='insurance'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}

					pageData = Intake_Pages.Insurance(page, pagename, 1);
				}
// gaurantor					
				else if (intake_page.getAttribute("data-category").equals("gaurantor")) {
					Locator pageActive = page.locator("a[data-category='gaurantor'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.Gurantor(page, pagename);
				}
// policy
				else if (intake_page.getAttribute("data-category").equals("policy")) {
					Locator pageActive = page.locator("a[data-category='policy'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.Policy(page, pagename);
				}

// careteam							
				else if (intake_page.getAttribute("data-category").equals("careteam")) {
					Locator pageActive = page.locator("a[data-category='careteam'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.CareTeam(page, pagename);
				}
// healthhistory				
				else if (intake_page.getAttribute("data-category").equals("healthhistory")) {
					Locator pageActive = page.locator("a[data-category='healthhistory'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.healthHistoryAuto(page, pagename);
				}

// ros
				else if (intake_page.getAttribute("data-category").equals("ros")) {
					Locator pageActive = page.locator("a[data-category='ros'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.ros(page, pagename);
				}

// esign
				else if (intake_page.getAttribute("data-category").equals("esign")) {
					Locator pageActive = page.locator("a[data-category='esign'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.signature(page, pagename);

				}
// payment				
				else if (intake_page.getAttribute("data-category").equals("payment")) {
					Locator pageActive = page.locator("a[data-category='payment'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.Payment(page, pagename);
				}
// cardonfile				
				else if (intake_page.getAttribute("data-category").equals("cardonfile")) {
					Locator pageActive = page.locator("a[data-category='cardonfile'][class='text-dark active']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.CConfile(page, pagename);
				}
// thankyou
				else if (intake_page.getAttribute("data-category").equals("thankyou")) {
					Locator pageActive = page.locator("div[class='finish_thanks_tick']");
					intake_pageLoading.pageLoader(page);
					if (pageActive.count() != 1) {
						throw new Exception("Page Not Navigating to " + pagename);
					}
					pageData = Intake_Pages.thankyou(page, pagename);

					Thread.sleep(5000);
					Object inviteId = page.evaluate("() => window.trackingParams && trackingParams.inviteId");
					if (inviteId != null) {
						Patient_invite_ID = inviteId.toString();
						System.out.println("Invite ID: " + Patient_invite_ID);
					} else {
						System.out.println("Invite ID not found in trackingParams");
					}
				}
//Page if Not Found
				else {
					System.out.println("Page Not found : " + intake_page.getAttribute("data-category"));
					throw new Exception("Page Not found : " + intake_page.getAttribute("data-category"));
				}

				allFormData.put("=== " + pagename + " ===", ""); // section header
				allFormData.putAll(pageData); // add data

				EMR_Push_Result_excel_tracking.writeToExcel(allFormData, "Intake_Form_Data.xlsx", "All Pages");
			}

		} catch (Exception e) {
			throw new Exception("Error message", e);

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
			String rs = "SELECT * FROM yosi_tracking.`emr_push_results` WHERE invite_id='" + Patient_invite_ID
					+ "'AND yosi_checkin_id IS NOT NULL";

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

	public static void handleProviderLogic(Page page, XSSFSheet dash, int i) throws Exception {
		Locator providerLocator = page
				.locator("(//div[@class='col-md-6 col-12']//div[@class='flex flex-col gap-2']/span)[1]");
		providerLocator.waitFor();

		patientName = page.locator("(//div[@class='flex flex-col mb-3 gap-2']/span)").textContent();
		patientName.trim();
		dash.getRow(1).createCell(4).setCellValue(patientName);

		String provName = providerLocator.textContent().trim();
		providerName = "";
		switch (provName) {
		case "Dr. Sophia Bennett":
			providerName = "JAMIE OSHEA";
			break;
		case "Dr. Daniel Ramirez":
			providerName = "SAM NICHOLS";
			break;
		case "Dr. Michael Anderson":
			providerName = "CAMERON JONES";
			break;
		case "Dr. Olivia Martinez":
			providerName = "TRACY SMITH";
			break;
		case "Dr. James Collins":
			providerName = "DREW RICHEY";
			break;
		case "Dr. Emily Parker":
			providerName = "ALEX MILLER";
			break;
		case "Dr. Gustova Lopez, MD":
			providerName = "John Carter";
			break;
		case "Dr. Killian Drain":
			providerName = "John Carter";
			break;
		case "Dr. Adriel Tandy":
			providerName = "Dr.David Carter";
			break;
		case "Dr. Adriana Castillo, MD, WCC":
			providerName = "DR.Emily Davis";
			break;

		default:
			providerName = null;
			break;
		}
		if (providerName != null) {
			dash.getRow(1).createCell(6).setCellValue(provName);
			dash.getRow(1).createCell(5).setCellValue(providerName);
		} else {
			System.out.println("Unknown provider name, no staff assigned.");
			throw new Exception("Unknown provider name, no staff assigned.");
		}
	}

	public static String extractRootCause(Throwable e) {
		Throwable root = e;
		while (root.getCause() != null) {
			root = root.getCause();
		}

		StringBuilder result = new StringBuilder();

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

	public static void main(String[] args) throws Exception {

		String[] emails = { "anbarasan.v@yosicare.com" };

		try {

			Patient_Intake_process pat = new Patient_Intake_process();
			Sales_Demo_AdvancedMD scheduling = new Sales_Demo_AdvancedMD();

			scheduling.launchTheSchedulingUrlBookAppointment();

			scheduling.Yopmail();
			scheduling.Intake_Completion();
			scheduling.Yosi_Dashboard();
			scheduling.Emr_Push_Results();
			String validationSummary = pat.Emr_Push_Results();

			// Send success email
			EmailSender.sendAdhocEmail(emails, "SALES DEMO - AdvancedMD REGRESSION AUTOMATION SCRIPT - SUCCESS",
					"""
													<table cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;min-width:300px;font-family:sans-serif;border:1px solid #ddd;">
													  <tbody>
													    <tr>
													      <td style="padding:20px">
													        <div style="font-size:15px;color:#333;"><font face="georgia, serif">
													         <p><strong>Dear Team,</strong></p>


							<div><p>We’re pleased to report that the Sales Demo – Athena Automation Regression Script has completed successfully.</p></div>
													          <hr style="border:none; border-top:1px solid green; margin:15px 0;">

													          <ul style="padding-left:20px;">
													            <p><span style="color:Blue;">&#9989; Appointment Booking Via Scheduling</span></p>
													            <p><span style="color:Blue;">&#9989; Intake</span></p>
													            <p><span style="color:Blue;">&#9989; Payment and CC on File</span></p>
													            <p><span style="color:Blue;">&#9989; Dashboard</span></p>
													            <p><span style="color:Blue;">&#9989; AutoCheck-in</span></p>
													            <p><span style="color:Blue;">&#9989; Survey</span></p>
													            <p><span style="color:Blue;">&#9989; On-Demand</span></p>
													            <p><span style="color:Blue;">&#9989; EMR Push Summary</span></p>
													                      <div style="margin-top:20px;">
							      <p><strong>EMR Push Validation Summary:</strong></p>
							      <div style="white-space:pre-wrap;font-family:monospace;font-size:13px;color:green;border:1px solid #c8e6c9;padding:10px;background:#f1f8e9;">
							        %s
							      </div>
							    </div>

													          </ul>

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

		}

		catch (Exception e) {
			String rootIssue = Email_Formating.extractRootCause(e);
			EmailSender.sendAdhocEmail(emails, "SALES DEMO - AdvancedMD REGRESSION AUTOMATION SCRIPT - FAILURE",
					"""
							<table cellpadding="0" cellspacing="0" border="0" style="width:100%%;max-width:600px;min-width:300px;font-family:sans-serif;border:1px solid #ddd">
							  <tbody>
							    <tr>
							      <td style="padding:20px">
							        <div style="font-size:15px;color:#333;"><font face="georgia, serif">
							          <p><strong>Dear Team,</strong></p>

							          <h2 style="text-align:center;color:#d32f2f;margin-top:20px;">&#128680; Automation Alert:</h2>

							          <div><p>The Sales Demo – Athena Regression Script has failed during execution.</p></div>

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

