package sample.org;

import java.awt.Dimension;
import java.awt.Toolkit;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.FrameLocator;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.WaitForSelectorState;

public class Patient_Intake_process extends EMR_Push_Result_excel_tracking {
	Playwright playwright;

	static String Patient_invite_ID = "";
	static String DashUserName = "mattheworder@yosicare.com";
	static String Dashpassword = "Yosihealth20251!";

	static String practice_id = "900301";
	static String DOB = "10/10/1990";

	static String registrationUrl = "";

	// Payment
	static String expectedSpecialityCopay = "$40.00";
	static String expectedOtherAmt = "$50.00";
	static String expectedEmrCopay = "$1.00";
	static String expectedPastDue = "$250.00";

	List<String> emrPushResults = new ArrayList<>();

	//Preprod Data-Base
	
//	String hostaddress = "pre-prod-cluster-cluster.cluster-cwsxzfwy57we.us-west-2.rds.amazonaws.com";
//	String username = "anbarasan.v";
//	String password = "1yVWoKQ89c&jUqEg";

	
	//Demo Data-Base
	
	String hostaddress = "yosi-demo-cluster.cluster-cwsxzfwy57we.us-west-2.rds.amazonaws.com";
	String username = "anbarasan.v";
	String password = "1yVWoKQ89c&jUqEg";

	@SuppressWarnings("resource")
	public void Yopmail() throws Exception {
		try (Playwright playwright = Playwright.create()) {
			Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(false));
			Page page = browser.newPage();

			File f = new File("C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_Athena_Regression\\Excel_Input_file\\Athena_SalesDemo.xlsx");
			FileInputStream file = new FileInputStream(f);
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
			System.out.println(e);
			throw new Exception("Error Message: "+e);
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

	public void SelfCheckInCompletion() throws Exception {
		try (Playwright playwright = Playwright.create()) {
			APIRequest request = playwright.request();
			APIRequestContext context = request.newContext();

			String url = "https://demoapi.yosicare.com/pushemr/yosiathena/v1/athenaselfcheckin";

			String formData = "practice_id=" + URLEncoder.encode(String.valueOf(practice_id), StandardCharsets.UTF_8)
					+ "&invite_id=" + URLEncoder.encode(String.valueOf(Patient_invite_ID), StandardCharsets.UTF_8);

			APIResponse response = context.post(url, RequestOptions.create()
					.setHeader("Content-Type", "application/x-www-form-urlencoded").setData(formData));

			System.out.println("Status: " + response.status());
			assert response.status() == 200 : "Expected 200 OK";
		} catch (Exception e) {
			throw new Exception("Error message", e);

		}
	}

	@SuppressWarnings("resource")
	public void Yosi_Dashboard() throws Exception {

		File f = new File("C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_Athena_Regression\\Excel_Input_file\\Athena_SalesDemo.xlsx");
		FileInputStream file = new FileInputStream(f);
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

	public String Emr_Push_Results() throws Exception {
		Connection con = null;
		Statement statement = null;
		ResultSet emr_result = null;
		Workbook workbook = new XSSFWorkbook();
		Sheet sheet = workbook.createSheet("EMR Status Summary");

		Row header = sheet.createRow(0);
		header.createCell(0).setCellValue("Invite ID");
		header.createCell(1).setCellValue("Section");
		header.createCell(2).setCellValue("Status");
		header.createCell(3).setCellValue("Pass/Fail");

		int rowNum = 1;
		StringBuilder overallSummary = new StringBuilder(
				"<h2 style=\"text-align: center;\">EMR Status Validation Report</h2>");
		ObjectMapper mapper = new ObjectMapper();

		System.out.println("Waiting for EMR Push Result..,(4 Mins...)");
		Thread.sleep(240000);

		try {
			con = DriverManager.getConnection("jdbc:mysql://" + hostaddress, username, password);
			statement = con.createStatement();
			String query = "SELECT * FROM yosi_tracking.emr_push_results WHERE invite_id = '" + Patient_invite_ID
					+ "'AND yosi_checkin_id IS NOT NULL";
			emr_result = statement.executeQuery(query);

			boolean foundAny = false;

			while (emr_result.next()) {
				foundAny = true;
				String resultsJson = emr_result.getString("results");
				if (resultsJson == null || resultsJson.trim().isEmpty()) {
					System.out.println("Found empty JSON result for invite_id: " + Patient_invite_ID);
					continue;
				}

				JsonNode root = mapper.readTree(resultsJson);
				Map<String, List<String>> statusSummary = new LinkedHashMap<>();
				collectStatus("root", root, statusSummary);

				for (Map.Entry<String, List<String>> entry : statusSummary.entrySet()) {
					String section = entry.getKey();
					List<String> statuses = entry.getValue();
					String statusText = String.join(", ", statuses);

					boolean hasError = statuses.stream().anyMatch(s -> s == null || s.equalsIgnoreCase("false")
							|| s.equalsIgnoreCase("null") || s.contains("Failed"));

					String result = hasError ? "FAIL" : "PASS";
					String emoji = hasError ? "&#10060;<b></b> " : "&#9989;<b></b>";

					overallSummary.append(emoji).append(" Section: ").append(section).append("\n  Details: ")
							.append(statusText).append("\n\n");

					Row row = sheet.createRow(rowNum++);
					row.createCell(0).setCellValue(Patient_invite_ID);
					row.createCell(1).setCellValue(section);
					row.createCell(2).setCellValue(truncateForExcel(statusText));
					row.createCell(3).setCellValue(result);
				}
			}

			if (foundAny) {
				for (int i = 0; i < 4; i++) {
					sheet.autoSizeColumn(i);
				}
				try (FileOutputStream fileOut = new FileOutputStream("emr_status_report.xlsx")) {
					workbook.write(fileOut);
				}
				workbook.close();

				System.out.println("Excel report generated: emr_status_report.xlsx");
				System.out.println(overallSummary.toString());
			}

			return overallSummary.toString();

		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception("Error processing EMR push results", e);
		} finally {
			if (emr_result != null)
				emr_result.close();
			if (statement != null)
				statement.close();
			if (con != null)
				con.close();
		}
	}

}
