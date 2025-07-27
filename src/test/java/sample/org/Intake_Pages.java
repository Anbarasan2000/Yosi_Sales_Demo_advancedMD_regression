package sample.org;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import org.apache.poi.xssf.usermodel.XSSFSheet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

public class Intake_Pages {
	public static void pageLoader(Page page) {
		try {
			page.waitForSelector("div.common-loader",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(2000));
		} catch (PlaywrightException ignored) {
			// Loader didn't appear
		}
		page.waitForSelector("div.common-loader",
				new Page.WaitForSelectorOptions().setState(WaitForSelectorState.HIDDEN));
	}

	@SuppressWarnings("deprecation")
	public static void patientVerification(Page page, String dob) throws InterruptedException {
		Thread.sleep(5000);
		Locator dobInput = page.locator("input[data-labelname='Patient Date of Birth']");

		if (dobInput.count() == 0) {
			throw new RuntimeException("Patient DOB input not found!");
		}

		dobInput.click();
		dobInput.fill("");
		dobInput.type(dob);

		page.keyboard().press("Escape");

		page.locator("input[data-option='Myself']").first().click(new Locator.ClickOptions().setForce(true));

		Thread.sleep(500);

		page.locator("button[type='submit']").click();
	}

	public static void Demographics(Page page) throws InterruptedException {
		pageLoader(page);
		Locator locator = page.locator("section:not(.hide) div.form-group input[data-labelname]");
		if (locator.count() > 0) {
			for (int i = 0; i < locator.count(); i++) {
				Locator inputField = locator.nth(i);
				String label = inputField.getAttribute("data-labelname");
				if (label != null && !label.isEmpty()) {

					Locator field = inputField.first();
					String type = field.getAttribute("type");
					String placeholder = field.getAttribute("placeholder");
					String label1 = field.getAttribute("data-labelname");
					String valueToFill = null;

					boolean isEmpty = field.inputValue().trim().isEmpty();

					switch (type.toLowerCase()) {
					case "email":
						valueToFill = "test@example.com";
						break;

					case "text":
						if ("text".equals(type) && isEmpty && "City" != label1 && "State" != label1) {
							valueToFill = label1;
						}

						else if ("text".equals(type) && "City".equalsIgnoreCase(label1)) {
							valueToFill = "Schenectady";
						}

						else if ("text".equals(type) && "State".equalsIgnoreCase(label1)) {
							valueToFill = "NY";
						}
						break;

					case "tel":
						if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
							field.fill("10/10/1990");
							page.waitForTimeout(500);

						} else if ("SSN".equalsIgnoreCase(label1)) {
							valueToFill = "111111111";
						} else if ("Zip Code".equalsIgnoreCase(label1)) {
							valueToFill = "10001";

						}

						else if (label1 != null && (label1.equalsIgnoreCase("Mobile Phone")
								|| label1.equalsIgnoreCase("Home Phone") || label1.equalsIgnoreCase("Work Phone"))) {
							valueToFill = "9999999999";
						}
						break;

					default:
//						System.out.println("Unrecognized input type or label: " + label);
					}

					if (valueToFill != null && isEmpty) {
						try {
							field.fill(valueToFill);
						} catch (Exception e) {
						}
					} else {
//						System.out.println("Skipped (already filled): " + label);
					}

				}
			}

		}

		// Upload images
		Locator group1 = page.locator("section:not(.hide) div.form-group");
		Locator fileInputs = group1.locator("div:not(.hide) input[type='file']:not([id=\"input-image\"])");
		if (fileInputs.count() > 0) {
			int fileCount = fileInputs.count();
			System.out.println("Found file inputs: " + fileCount);

			List<String> filePaths = Arrays.asList(
					"C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_Athena_Regression\\InsuranceFiles\\Insurance.jpg",
					"C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_Athena_Regression\\InsuranceFiles\\insuranceBack.jpg");

			for (int i2 = 0; i2 < Math.min(fileCount, filePaths.size()); i2++) {
				Locator fileInput = fileInputs.nth(i2);

				// Upload file
				fileInput.setInputFiles(Paths.get(filePaths.get(i2)));
				System.out.println("Uploaded: " + filePaths.get(i2));

				// Wait for modal to appear
				Locator modalSaveBtn = page
						.locator("div.modal.fade.show div div div div.common-action-btn.col-3.text-center.save-modal");
				try {
					// Wait until save button is visible
					modalSaveBtn.waitFor(
							new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
					modalSaveBtn.click();
//								System.out.println("Clicked Save for: " + filePaths.get(i2));
				} catch (Exception e) {
//								System.out.println("Save button not found or failed to click for: " + filePaths.get(i2));
				}

				page.waitForTimeout(8000);
			}
			pageLoader(page);
		}

		Locator radios = page.locator("section:not(.hide) div.form-group input[type='radio']");

		if (radios.count() > 0) {
			// Step 1: Group radios by 'name'
			Map<String, List<Locator>> groupedRadios = new HashMap<>();

			for (int i = 0; i < radios.count(); i++) {
				Locator radio = radios.nth(i);
				String name = radio.getAttribute("name");

				if (name != null && !name.trim().isEmpty()) {
					groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
				}
			}

			// Step 2: Process each group
			for (Map.Entry<String, List<Locator>> group : groupedRadios.entrySet()) {
				List<Locator> groupRadios = group.getValue();

				// ✅ Check if any radio in this group is already selected
				boolean isSelected = false;
				for (Locator radio : groupRadios) {
					if ("true".equalsIgnoreCase(radio.getAttribute("checked"))) {
						isSelected = true;
						break;
					}
				}

				// ✅ Skip if already selected
				if (isSelected) {
//					System.out.println("Skipping question '" + group.getKey() + "' (already answered)");
					continue;
				}

				// ✅ Select 'yes' if available, else random
				Locator selectedRadio = null;
				for (Locator radio : groupRadios) {
					String value = radio.getAttribute("value");
					if ("yes".equalsIgnoreCase(value)) {
						selectedRadio = radio;
						break;
					}
				}

				if (selectedRadio == null) {
					selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
				}

				// ✅ Click the associated label
				String radioId = selectedRadio.getAttribute("id");
				if (radioId != null && !radioId.isEmpty()) {
					Locator label = page.locator("label[for='" + radioId + "']");
					label.scrollIntoViewIfNeeded();
					label.click();
//					System.out.println("Selected: " + selectedRadio.getAttribute("value") + " for question '"
//							+ group.getKey() + "'");
				} else {
					// Fallback: click input directly
					selectedRadio.scrollIntoViewIfNeeded();
					selectedRadio.click();
//					System.out.println("Selected (no label): " + selectedRadio.getAttribute("value") + " for question '"
//							+ group.getKey() + "'");
				}
			}
		}

		Locator select = page.locator("section:not(.hide) div.form-group select");
		if (select.count() > 0) {
			for (int i = 0; i < select.count(); i++) {
				Locator currentSelect = select.nth(i);
				List<String> options = new ArrayList<>();

				int optionCount = currentSelect.locator("option").count();
				for (int j = 0; j < optionCount; j++) {
					String option = currentSelect.locator("option").nth(j).textContent().trim();
					if (!option.isEmpty()) {
						options.add(option);
					}
				}

				if (!options.isEmpty()) {
					Optional<String> selfOption = options.stream().filter(opt -> opt.equalsIgnoreCase("Self"))
							.findFirst();

					String selected = selfOption.orElseGet(() -> options.get(new Random().nextInt(options.size())));
					currentSelect.selectOption(new SelectOption().setLabel(selected));
				}
			}
		}
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				continueBtn.first().click();
				page.waitForTimeout(3000);
			} catch (Exception e) {

			}
		}

	}

	public static void CustomPage(Page page) throws InterruptedException {

		// 1. Radio Buttons
		pageLoader(page);

		Locator radios = page.locator("section:not(.hide) div.form-group input[type='radio']");

		if (radios.count() > 0) {
			// Step 1: Group radios by 'name'
			Map<String, List<Locator>> groupedRadios = new HashMap<>();

			for (int i = 0; i < radios.count(); i++) {
				Locator radio = radios.nth(i);
				String name = radio.getAttribute("data-labelname");

				if (name != null && !name.trim().isEmpty()) {
					groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
				}
			}

			// Step 2: Process each group
			for (Map.Entry<String, List<Locator>> group : groupedRadios.entrySet()) {
				List<Locator> groupRadios = group.getValue();

				// ✅ Check if any radio in this group is already selected
				boolean isSelected = false;
				for (Locator radio : groupRadios) {
					if ("true".equalsIgnoreCase(radio.getAttribute("checked"))) {
						isSelected = true;
						break;
					}
				}

				// ✅ Skip if already selected
				if (isSelected) {
					System.out.println("Skipping question '" + group.getKey() + "' (already answered)");
					continue;
				}

				// ✅ Select 'yes' if available, else random
				Locator selectedRadio = null;
				for (Locator radio : groupRadios) {
					String value = radio.getAttribute("value");
					if ("yes".equalsIgnoreCase(value)) {
						selectedRadio = radio;
						break;
					}
				}

				if (selectedRadio == null) {
					selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
				}

				// ✅ Click the associated label
				String radioId = selectedRadio.getAttribute("id");
				if (radioId != null && !radioId.isEmpty()) {
					Locator label = page.locator("label[for='" + radioId + "']");
					label.scrollIntoViewIfNeeded();
					label.click();
//					System.out.println("Selected: " + selectedRadio.getAttribute("value") + " for question '"
//							+ group.getKey() + "'");
				} else {
					// Fallback: click input directly
					selectedRadio.scrollIntoViewIfNeeded();
					selectedRadio.click();
//					System.out.println("Selected (no label): " + selectedRadio.getAttribute("value") + " for question '"
//							+ group.getKey() + "'");
				}
			}
		}

		// Select Dropdown
		Locator select = page.locator("section:not(.hide) div.form-group select");
		if (select.count() > 0) {
			for (int i = 0; i < select.count(); i++) {
				Locator currentSelect = select.nth(i);
				List<String> options = new ArrayList<>();

				int optionCount = currentSelect.locator("option").count();
				for (int j = 0; j < optionCount; j++) {
					String option = currentSelect.locator("option").nth(j).textContent().trim();
					if (!option.isEmpty()) {
						options.add(option);
					}
				}

				if (!options.isEmpty()) {
					Optional<String> selfOption = options.stream().filter(opt -> opt.equalsIgnoreCase("Self"))
							.findFirst();

					String selected = selfOption.orElseGet(() -> options.get(new Random().nextInt(options.size())));
					currentSelect.selectOption(new SelectOption().setLabel(selected));
				} else {

				}
			}
		}

		// Text
		Locator locator = page.locator("section:not(.hide) div.form-group input[data-labelname]");
		if (locator.count() > 0) {
			for (int i = 0; i < locator.count(); i++) {
				Locator inputField = locator.nth(i);
				String label = inputField.getAttribute("data-labelname");
				if (label != null && !label.isEmpty()) {

					Locator field = inputField.first();
					String type = field.getAttribute("type");
					String placeholder = field.getAttribute("placeholder");
					String label1 = field.getAttribute("data-labelname");
					String valueToFill = null;

					boolean isEmpty = field.inputValue().trim().isEmpty();

					switch (type.toLowerCase()) {
					case "email":
						valueToFill = "test@example.com";
						break;

					case "text":
						if ("text".equals(type) && isEmpty && "City" != label1 && "State" != label1) {
							valueToFill = label1;
						}

						else if ("text".equals(type) && "City".equalsIgnoreCase(label1)) {
							valueToFill = "Schenectady";
						}

						else if ("text".equals(type) && "State".equalsIgnoreCase(label1)) {
							valueToFill = "NY";
						} else if ("text".equals(type)) {
							valueToFill = label1;
						}
						break;

					case "tel":
						if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
							field.fill("10/10/1990");
							page.waitForTimeout(500);
						} else if ("SSN".equalsIgnoreCase(label1)) {
							valueToFill = "111111111";
						} else if ("Zip Code".equalsIgnoreCase(label1)) {
							valueToFill = "10001";

						} else if ("tel".equals(type)) {
							valueToFill = "45";

						}

						else if (label1 != null && (label1.equalsIgnoreCase("Mobile Phone")
								|| label1.equalsIgnoreCase("Home Phone") || label1.equalsIgnoreCase("Work Phone"))) {
							valueToFill = "9999999999";
						}
						break;

					default:
//						System.out.println("Unrecognized input type or label: " + label);
					}

					if (valueToFill != null && isEmpty) {
						try {
							field.fill(valueToFill);
						} catch (Exception e) {
						}
					} else {
//						System.out.println("Skipped (already filled or no value set): " + label);
					}

				}
			}
			Locator continueBtn = page.locator("form.activeform button.submit_form")
					.filter(new Locator.FilterOptions().setHasText("Continue"));
			if (continueBtn.count() > 0) {
				try {
					continueBtn.first().click();
					page.waitForTimeout(3000);
				} catch (Exception e) {

				}
			}
		}

	}

	public static void Insurance(Page page) throws InterruptedException {

		pageLoader(page);
		Locator formGroups = page.locator("section:not(.hide) div.form-group");

		for (int ij = 0; ij < formGroups.count(); ij++) {
			Locator group = formGroups.nth(ij);

			// Get question label
			Locator labelLocator = group.locator("label").first();
			if (labelLocator.count() == 0) {
//				System.out.println("Skipping form-group #" + ij + " — no label found.");
				continue;
			}

			String question = group.locator("label").first().textContent().trim();
			if (question.isEmpty()) {
				Locator hiddenLabel = group.locator("input.sectionfieldname");
				if (hiddenLabel.count() > 0)
					question = hiddenLabel.first().getAttribute("value");
			}

//1. Radio Buttons

			Locator radios = page.locator("section:not(.hide) div.form-group input[type='radio']");

			if (radios.count() > 0) {
				Map<String, List<Locator>> groupedRadios = new HashMap<>();

				for (int i = 0; i < radios.count(); i++) {
					Locator radio = radios.nth(i);
					String name = radio.getAttribute("data-labelname");

					if (name != null && !name.trim().isEmpty()) {
						groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
					}
				}

				for (Map.Entry<String, List<Locator>> groupradio : groupedRadios.entrySet()) {
					@SuppressWarnings("unused")
					String groupName = groupradio.getKey();
					List<Locator> groupRadios = groupradio.getValue();

					Locator yesRadio = null;
					@SuppressWarnings("unused")
					Locator noRadio = null;
					Locator selectedRadio = null;

					for (Locator radio : groupRadios) {
						String value = radio.getAttribute("value");
						if ("Y".equalsIgnoreCase(value)) {
							yesRadio = radio;
						} else if ("N".equalsIgnoreCase(value)) {
							noRadio = radio;
						}

						// Check if selected
						boolean checked = Boolean.parseBoolean(radio.evaluate("el => el.checked").toString());
						if (checked) {
							selectedRadio = radio;
						}
					}

					if (selectedRadio != null) {
						String selectedValue = selectedRadio.getAttribute("value");
						if ("Y".equalsIgnoreCase(selectedValue)) {
//							System.out.println("✅ Skipping group '" + groupName + "' (Yes already selected)");
							continue;
						} else if ("N".equalsIgnoreCase(selectedValue) && yesRadio != null) {
							// Change No → Yes
							String id = yesRadio.getAttribute("id");
							Locator label = page.locator("label[for='" + id + "']");
							label.scrollIntoViewIfNeeded();
							label.click();
//							System.out.println("🔁 Changed selection to: Yes for group '" + groupName + "'");
							continue;
						} else {
//							System.out.println("✅ Skipping group '" + groupName + "' (Other option selected)");
							continue;
						}
					}

					// If no option was selected, choose Yes if available
					Locator toClick = yesRadio != null ? yesRadio
							: groupRadios.get(new Random().nextInt(groupRadios.size()));

					String id = toClick.getAttribute("id");
					if (id != null && !id.isEmpty()) {
						Locator label = page.locator("label[for='" + id + "']");
						label.scrollIntoViewIfNeeded();
						label.click();
					} else {
						toClick.scrollIntoViewIfNeeded();
						toClick.click();
					}

//					System.out.println("✅ Selected: " + toClick.getAttribute("value") + " for group '" + groupName + "'");
				}
			}

			pageLoader(page);
			// Select Dropdown
			Locator select = group.locator("select");
			if (select.count() > 0) {
				String currentValue = select.inputValue().trim(); // Get currently selected option

				// If something is already selected, just print and skip
				if (!currentValue.isEmpty()) {
//					System.out.println("[Dropdown] " + question + ": Already selected -> " + currentValue);
					continue;
				}

				List<String> options = new ArrayList<>();
				String selected = null;

				int optionCount = select.locator("option").count();
				for (int j = 0; j < optionCount; j++) {
					String option = select.locator("option").nth(j).textContent().trim();
					if (!option.isEmpty()) {
						options.add(option);
					}
				}

				if (!options.isEmpty()) {
					// Prioritize selecting "Self"
					Optional<String> selfOption = options.stream().filter(opt -> opt.equalsIgnoreCase("Self"))
							.findFirst();

					if (selfOption.isPresent()) {
						selected = selfOption.get();
					} else {
						selected = options.get(new Random().nextInt(options.size()));
					}

					select.selectOption(new SelectOption().setLabel(selected));
//					System.out.println("[Dropdown] " + question + ": Selected -> " + selected);
				} else {
//					System.out.println("[Dropdown] " + question + ": Already Selected -> " + selected);
				}
				continue;
			}
			// Upload images
			Locator fileInputs = group.locator("div:not(.hide) input[type='file']:not([id=\"input-image\"])");
			if (fileInputs.count() > 0) {
				int fileCount = fileInputs.count();
//				System.out.println("Found file inputs: " + fileCount);

				List<String> filePaths = Arrays.asList(
						"C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\InsuranceFiles\\Insurance.jpg",
						"C:\\Users\\Anbarasan\\eclipse-workspace\\Sales_Demo_AdvancedMD_Regression\\InsuranceFiles\\insuranceBack.jpg");

				for (int i2 = 0; i2 < Math.min(fileCount, filePaths.size()); i2++) {
					Locator fileInput = fileInputs.nth(i2);

					// Upload file
					fileInput.setInputFiles(Paths.get(filePaths.get(i2)));
//					System.out.println("Uploaded: " + filePaths.get(i2));

					// Wait for modal to appear
					Locator modalSaveBtn = page.locator(
							"div.modal.fade.show div div div div.common-action-btn.col-3.text-center.save-modal");
					try {
						// Wait until save button is visible
						modalSaveBtn.waitFor(
								new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
						modalSaveBtn.click();
//						System.out.println("Clicked Save for: " + filePaths.get(i2));
					} catch (Exception e) {
//						System.out.println("Save button not found or failed to click for: " + filePaths.get(i2));
					}

					page.waitForTimeout(8000);
				}
				pageLoader(page);
			}

			// text box and Date filed

			Locator input = group.locator("input[data-labelname]");

			if (input.count() > 0) {
				Locator field = input.first();
				String type = field.getAttribute("type");
				String placeholder = field.getAttribute("placeholder");
				String label = field.getAttribute("data-labelname");
				String valueToFill = null;

				boolean isEmpty = field.inputValue().trim().isEmpty();

				switch (type.toLowerCase()) {

				case "text":
					if (label.contains("Policy number") && isEmpty) {

						valueToFill = "ABC12345678";

					} else if (label.contains("Group id") && isEmpty) {
						valueToFill = "Abc123";
					} else if (label.contains("First Name") && isEmpty) {
						valueToFill = label;
					} else if (label.contains("Last Name") && isEmpty) {
						valueToFill = label;
					} else if (label.contains("Address1") && isEmpty) {
						valueToFill = label;
					} else if (label.contains("Address2") && isEmpty) {
						valueToFill = label;
					} else if (label.contains("City") && isEmpty) {
						valueToFill = label;
					} else if (label.contains("State") && isEmpty) {
						valueToFill = label;
					}
					break;

				case "tel":
					if ("MM/DD/YYYY".contains(placeholder) && isEmpty) {
						field.fill("10/10/1990");
						page.waitForTimeout(500);
//						System.out.println(question + ": Filled -> 10/10/1990");

					} else if ("Zip".equalsIgnoreCase(label)) {
						valueToFill = "12345";
					}
					break;

				default:
//					System.out.println("Unrecognized input type or label: " + label);
				}

				if (valueToFill != null && isEmpty) {
					try {
						field.fill(valueToFill);
//						System.out.println("[Input] " + question + ": Filled -> " + valueToFill);
					} catch (Exception e) {
//						System.out.println("Failed to fill input for: " + question);
					}
				} else {
//					System.out.println("[Input] Skipped (already filled): " + label);
				}
			}

		}
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {

				continueBtn.click(new Locator.ClickOptions().setForce(true));
				page.waitForTimeout(3000);
				pageLoader(page);
				Locator modal = page.locator(
						"div[class='modal fade show'] div[class='modal-dialog modal-dialog-centered'] div[class='modal-content common-modal']");

				if (modal.count() > 0 && modal.isVisible()) {
					// Wait for any overlay loader to disappear
					page.waitForSelector(".common-loader", new Page.WaitForSelectorOptions()
							.setState(WaitForSelectorState.DETACHED).setTimeout(10000));

					// Click the "Yes" radio button
					Locator yesLabel = page.locator("label[for='more_ins_no']");
					yesLabel.scrollIntoViewIfNeeded();
					yesLabel.click();

//					System.out.println("Modal detected: Clicked 'No'.");
					page.waitForTimeout(3000);
					pageLoader(page);
				} else {
//					System.out.println("Modal not present.");
				}
			} catch (Exception e) {
//				System.out.println("Continue button failed ");
			}
		}
	}

	@SuppressWarnings("deprecation")
	public static void Gurantor(Page page) throws InterruptedException {
		pageLoader(page);
		Locator formGroups = page.locator("section:not(.hide) div.form-group");

		for (int ij = 0; ij < formGroups.count(); ij++) {
			Locator group = formGroups.nth(ij);

			// Get question label
			Locator labelLocator = group.locator("label").first();
			if (labelLocator.count() == 0) {
//				System.out.println("Skipping form-group #" + ij + " — no label found.");
				continue;
			}

			String question = group.locator("label").first().textContent().trim();
			if (question.isEmpty()) {
				Locator hiddenLabel = group.locator("input.sectionfieldname");
				if (hiddenLabel.count() > 0)
					question = hiddenLabel.first().getAttribute("value");
			}

			// Select dropdown
			Locator select = group.locator("select");
			if (select.count() > 0) {
				List<String> options = new ArrayList<>();
				String selected = null;

				int optionCount = select.locator("option").count();
				for (int j = 0; j < optionCount; j++) {
					String option = select.locator("option").nth(j).textContent().trim();
					if (!option.isEmpty()) {
						options.add(option);
					}
				}

				if (!options.isEmpty()) {
					// Check if "Self" is available (case-insensitive match)
					Optional<String> selfOption = options.stream().filter(opt -> opt.equalsIgnoreCase("Self"))
							.findFirst();

					if (selfOption.isPresent()) {
						selected = selfOption.get();
					} else {
						selected = options.get(new Random().nextInt(options.size()));
					}

					select.selectOption(new SelectOption().setLabel(selected));
//					System.out.println("[Dropdown] " + question + ": Selected -> " + selected);
				}
				continue;
			}

			Locator radios = page.locator("section:not(.hide) div.form-group input[type='radio']");

			if (radios.count() > 0) {
				// Group radios by name
				Map<String, List<Locator>> groupedRadios = new HashMap<>();

				for (int i = 0; i < radios.count(); i++) {
					Locator radio = radios.nth(i);
					String name = radio.getAttribute("data-labelname");

					if (name != null && !name.trim().isEmpty()) {
						groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
					}
				}

				for (Map.Entry<String, List<Locator>> groupradio : groupedRadios.entrySet()) {
//					String groupName = groupradio.getKey();
					List<Locator> groupRadios = groupradio.getValue();

					boolean alreadySelected = false;
					Locator selectedRadio = null;

					for (Locator radio : groupRadios) {
						// Check if already selected
						boolean checked = Boolean.parseBoolean(radio.evaluate("el => el.checked").toString());
						if (checked) {
							alreadySelected = true;
							break;
						}
					}

					if (alreadySelected) {
//						System.out.println("✅ Skipping group '" + groupName + "' (already answered)");
						continue;
					}

					// Try to select "Yes", otherwise pick a random one
					for (Locator radio : groupRadios) {
						String value = radio.getAttribute("value");
						if (value != null && value.equalsIgnoreCase("yes")) {
							selectedRadio = radio;
							break;
						}
					}

					if (selectedRadio == null) {
						selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
					}

					// Click associated label
					String radioId = selectedRadio.getAttribute("id");

					if (radioId != null && !radioId.isEmpty()) {
						Locator label = page.locator("label[for='" + radioId + "']");
						if (label.count() > 0) {
							label.scrollIntoViewIfNeeded();
							label.click();
//							System.out.println("✅ Selected: " + selectedRadio.getAttribute("value") + " for group '"
//									+ groupName + "'");
						} else {
							selectedRadio.scrollIntoViewIfNeeded();
							selectedRadio.click();
//							System.out.println("⚠️ Fallback selected: " + selectedRadio.getAttribute("value")
//									+ " for group '" + groupName + "'");
						}
					} else {
						// Fallback if no ID found
						selectedRadio.scrollIntoViewIfNeeded();
						selectedRadio.click();
//						System.out.println("⚠️ Selected (no label): " + selectedRadio.getAttribute("value")
//								+ " for group '" + groupName + "'");
					}
				}
			}
			// Textboxs
			Locator input = group.locator("input[data-labelname]");
			if (input.count() > 0) {
				Locator field = input.first();
				String type = field.getAttribute("type");
				String placeholder = field.getAttribute("placeholder");
				String dataLabel = field.getAttribute("data-labelname");

				String valueToFill = null;

				boolean isEmpty = field.inputValue().trim().isEmpty();

				if ("email".equalsIgnoreCase(type)) {
					valueToFill = "test@example.com";

				} else if ("text".equalsIgnoreCase(type) && isEmpty) {
					valueToFill = "Test Value";

				} else if ("tel".equalsIgnoreCase(type)) {
					if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
						field.type("10/10/1990");
						page.keyboard().press("Escape");
						Thread.sleep(500);
//						System.out.println("[Input] " + question + ": Filled -> 10/10/1990");
						return;
					} else if ("SSN".equals(dataLabel)) {
						valueToFill = "111111111";
					} else if ("Zip Code".equals(dataLabel)) {
						valueToFill = "12345";
					} else if ("City".equals(dataLabel) && isEmpty) {
						valueToFill = "Schenectady";
					} else if ("State".equals(dataLabel) && isEmpty) {
						valueToFill = "NY";
					} else if ("Mobile Phone".equals(dataLabel) || "Home Phone".equals(dataLabel)
							|| "Work Phone".equals(dataLabel)) {
						valueToFill = "9999999999";
					}
				}

				if (valueToFill != null && isEmpty) {
					try {
						field.fill(valueToFill);
						System.out.println("[Input] " + question + ": Filled -> " + valueToFill);
					} catch (Exception e) {
//						System.out.println("Failed to fill input for: " + question);
					}
				} else {
//					System.out.println("[Input] Skipped (already filled): " + dataLabel);
				}
			}
		}
		// If For loop Ends Click Continue button to navigatinr next page
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				pageLoader(page);
				continueBtn.first().click();
				page.waitForTimeout(3000);
				pageLoader(page);
			} catch (Exception e) {
				System.out.println("Continue button failed");
			}
		}
	}

	public static void CareTeam(Page page) throws InterruptedException {
		pageLoader(page);
//		Thread.sleep(5000);
		Locator formGroups = page.locator("section:not(.hide) div.form-group");

		for (int ij = 0; ij < formGroups.count(); ij++) {
			Locator group = formGroups.nth(ij);

			// Get question label
			Locator labelLocator = group.locator("label").first();
			if (labelLocator.count() == 0) {
				System.out.println("Skipping form-group #" + ij + " — no label found.");
				continue;
			}

			String question = labelLocator.textContent().trim();
			if (question.isEmpty()) {
				Locator hiddenLabel = group.locator("input.sectionfieldname");
				if (hiddenLabel.count() > 0)
					question = hiddenLabel.first().getAttribute("value");
			}

			Locator select2Spans = group
					.locator("xpath=.//span[contains(@class,'select2-selection__rendered') and @data-labelname]"
							+ "//span[text()='Please type to search (or) select below' or text()='Please type pharmacy name to search']"
							+ "/ancestor::span[contains(@class,'select2-selection__rendered')]");

			int count = select2Spans.count();

			for (int s = 0; s < count; s++) {
				Locator select2Span = select2Spans.nth(s);
				String label = select2Span.getAttribute("data-labelname");
				System.out.println("Label found: " + label);

				try {
					// Click to activate Select2 dropdown
					select2Span.click();

					// Wait for input
					Locator inputBox = page.locator("input.select2-search__field");
					inputBox.waitFor();

					// Choose search term based on label
					String searchTerm = "Sam"; // default
					if (label != null && label.toLowerCase().contains("pharmacy")) {
						searchTerm = "Dua";
					}

					inputBox.fill(searchTerm);

					page.waitForTimeout(3000); // let results load

					Locator options = page.locator(".select2-results__option:not([title='zipcode'])");
					int optionCount = options.count();

					if (optionCount > 1) {
						Locator secondOption = options.nth(1);
//						String selectedText = secondOption.textContent().trim();
						secondOption.click();
//						System.out.println("[Select2] " + label + ": Selected -> " + selectedText);
					} else if (optionCount > 0) {
						Locator firstOption = options.first();
//						String selectedText = firstOption.textContent().trim();
						firstOption.click();
//						System.out.println("[Select2] " + label + ": Only one option -> " + selectedText);
					} else {
//						System.out.println("[Select2] " + label + ": No valid options found.");
					}

				} catch (Exception e) {
					System.out.println("[Select2] Failed to process: " + label + " - " + e.getMessage());
				}
			}
		}

		// If For loop Ends Click Continue button to navigatinr next page
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				pageLoader(page);
				continueBtn.first().click();
				page.waitForTimeout(3000);
				pageLoader(page);
			} catch (Exception e) {
//				System.out.println("Continue button failed");
			}
		}
	}

	public static void healthHistoryAuto(Page page) {

		page.waitForSelector("span#page_sub_head");
		String pageSubHead = page.locator("span#page_sub_head").textContent().trim();
		System.out.println(pageSubHead);
		if (pageSubHead.contains("Past medical conditions")) {

			for (int i1 = 0; i1 < 3; i1++) {

				try {

					pageLoader(page);
//					Thread.sleep(5000);
					// Click all 'Yes' buttons under health sections
					Locator yesButtons = page.locator(
							"//div[contains(@data-accessname,'_conditions') or contains(@data-accessname,'allergies') or contains(@data-accessname,'medications') or contains(@data-accessname,'surgeries')]//strong[contains(text(),'Yes')]");
					int yesCount = yesButtons.count();

					for (int i = 0; i < yesCount; i++) {
						Locator yes = yesButtons.nth(i);
						yes.scrollIntoViewIfNeeded();
						yes.click();
						page.waitForTimeout(1000);
					}

					Locator allDropdowns = page.locator("span[role='textbox']");
					int total = allDropdowns.count();
//					System.out.println("Dropdown fields found: " + total);
					for (int i = 0; i < total; i++) {
						Locator dropdown = allDropdowns.nth(i);
						String text = dropdown.textContent().trim();

						if (text.equalsIgnoreCase("Type to search or select from the list")
								|| text.equalsIgnoreCase("Specify the severity of your allergic reaction.")
								|| text.equalsIgnoreCase("For example: 2 x day, 4 x day, Bedtime, etc.")) {

							dropdown.scrollIntoViewIfNeeded();
							dropdown.click();

						}

						Locator searchBox = page.locator("input[type='search']");
						searchBox.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

						// Use a generic search keyword like 'a' to populate the list
						searchBox.fill("a");

						// Wait and select first valid result
						Locator options = page.locator(".select2-results__option");
						options.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

						int optionCount = options.count();
						if (optionCount > 0) {
//							String optionText = options.first().textContent().trim();
//							System.out.println("Selecting: " + optionText);
							options.first().click();
						} else {
//							System.out.println("No options found for dropdown #" + i);
						}
						page.waitForTimeout(1000);
					}

					// Click any visible 'Add' button
					Locator addButton = page.locator("div[data-type='form-submit']");
					if (addButton.count() > 0) {
						addButton.first().scrollIntoViewIfNeeded();
						addButton.first().click();
						page.waitForTimeout(2000);
					}

					// Click the Continue button
					Locator continueBtn = page.locator("//span[contains(.,'Continue')]");
					continueBtn.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
					continueBtn.first().click();
					pageLoader(page);

				} catch (Exception e) {
//					System.out.println("Error in healthHistoryAuto: " + e.getMessage());
				}
			}
			pageLoader(page);
			String pageSubHead1 = page.locator("span#page_sub_head").textContent().trim();
//			System.out.println(pageSubHead1);
			if (pageSubHead1.equals("- Summary")) {
				Locator continueBtn1 = page.locator("//span[contains(.,'Continue')]");
				continueBtn1.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
				continueBtn1.first().click();
				pageLoader(page);
			} else {
				throw new RuntimeException("❌ Summary Page Not Found. Found text: " + pageSubHead1);
			}

		} else {

			page.waitForTimeout(5000);
			String pageSubHead1 = page.locator("span#page_sub_head").textContent().trim();
//			System.out.println(pageSubHead1);
			if (pageSubHead1.equals("- Summary")) {
				Locator continueBtn = page.locator("//span[contains(.,'Continue')]");
				continueBtn.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
				continueBtn.first().click();
			} else {
				throw new RuntimeException("❌ Summary Page Not Found. Found text: " + pageSubHead1);
			}
		}

	}

	public static void Policy(Page page) throws InterruptedException {

		Locator radios = page.locator("section:not(.hide) div.form-group input[type='radio']");

		if (radios.count() > 0) {
			// Step 1: Group radios by 'name'
			Map<String, List<Locator>> groupedRadios = new HashMap<>();

			for (int i = 0; i < radios.count(); i++) {
				Locator radio = radios.nth(i);
				String name = radio.getAttribute("data-labelname");

				if (name != null && !name.trim().isEmpty()) {
					groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
				}
			}

			// Step 2: Process each group
			for (Map.Entry<String, List<Locator>> group : groupedRadios.entrySet()) {
				List<Locator> groupRadios = group.getValue();

				// ✅ Check if any radio in this group is already selected
				boolean isSelected = false;
				for (Locator radio : groupRadios) {
					if ("true".equalsIgnoreCase(radio.getAttribute("checked"))) {
						isSelected = true;
						break;
					}
				}

				// ✅ Skip if already selected
				if (isSelected) {
					System.out.println("Skipping question '" + group.getKey() + "' (already answered)");
					continue;
				}

				// ✅ Select 'yes' if available, else random
				Locator selectedRadio = null;
				for (Locator radio : groupRadios) {
					String value = radio.getAttribute("value");
					if ("yes".equalsIgnoreCase(value)) {
						selectedRadio = radio;
						break;
					}
				}

				if (selectedRadio == null) {
					selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
				}

				// ✅ Click the associated label
				String radioId = selectedRadio.getAttribute("id");
				if (radioId != null && !radioId.isEmpty()) {
					Locator label = page.locator("label[for='" + radioId + "']");
					label.scrollIntoViewIfNeeded();
					label.click();
					System.out.println("Selected: " + selectedRadio.getAttribute("value") + " for question '"
							+ group.getKey() + "'");
				} else {
					// Fallback: click input directly
					selectedRadio.scrollIntoViewIfNeeded();
					selectedRadio.click();
					System.out.println("Selected (no label): " + selectedRadio.getAttribute("value") + " for question '"
							+ group.getKey() + "'");
				}
			}
		}
		// Select Dropdown
		Locator select = page.locator("section:not(.hide) div.form-group select");
		if (select.count() > 0) {
			for (int i = 0; i < select.count(); i++) {
				Locator currentSelect = select.nth(i);
				List<String> options = new ArrayList<>();

				int optionCount = currentSelect.locator("option").count();
				for (int j = 0; j < optionCount; j++) {
					String option = currentSelect.locator("option").nth(j).textContent().trim();
					if (!option.isEmpty()) {
						options.add(option);
					}
				}

				if (!options.isEmpty()) {
					Optional<String> selfOption = options.stream().filter(opt -> opt.equalsIgnoreCase("Self"))
							.findFirst();

					String selected = selfOption.orElseGet(() -> options.get(new Random().nextInt(options.size())));
					currentSelect.selectOption(new SelectOption().setLabel(selected));
				} else {

				}
			}
		}

		// Text
		Locator locator = page.locator("section:not(.hide) div.form-group input[data-labelname]");
		if (locator.count() > 0) {
			for (int i = 0; i < locator.count(); i++) {
				Locator inputField = locator.nth(i);
				String label = inputField.getAttribute("data-labelname");
				if (label != null && !label.isEmpty()) {

					Locator field = inputField.first();
					String type = field.getAttribute("type");
					String placeholder = field.getAttribute("placeholder");
					String label1 = field.getAttribute("data-labelname");
					String valueToFill = null;

					boolean isEmpty = field.inputValue().trim().isEmpty();

					switch (type.toLowerCase()) {
					case "email":
						valueToFill = "test@example.com";
						break;

					case "text":
						if ("text".equals(type) && isEmpty && "City" != label1 && "State" != label1) {
							valueToFill = label1;
						}

						else if ("text".equals(type) && "City".equalsIgnoreCase(label1)) {
							valueToFill = "Schenectady";
						}

						else if ("text".equals(type) && "State".equalsIgnoreCase(label1)) {
							valueToFill = "NY";
						} else if ("text".equals(type)) {
							valueToFill = label1;
						}
						break;

					case "tel":
						if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
							field.fill("10/10/1990");
							page.waitForTimeout(500);
						} else if ("SSN".equalsIgnoreCase(label1)) {
							valueToFill = "111111111";
						} else if ("Zip Code".equalsIgnoreCase(label1)) {
							valueToFill = "10001";

						} else if ("tel".equals(type)) {
							valueToFill = "45";

						}

						else if (label1 != null && (label1.equalsIgnoreCase("Mobile Phone")
								|| label1.equalsIgnoreCase("Home Phone") || label1.equalsIgnoreCase("Work Phone"))) {
							valueToFill = "9999999999";
						}
						break;

					default:
//						System.out.println("Unrecognized input type or label: " + label);
					}

					if (valueToFill != null && isEmpty) {
						try {
							field.fill(valueToFill);
						} catch (Exception e) {
						}
					} else {
//						System.out.println("Skipped (already filled or no value set): " + label);
					}

				}
			}

		}

		Locator consentCheckbox = page.locator("input[type='checkbox']+label");

		if (consentCheckbox.count() > 0) {

			for (int i = 0; i < consentCheckbox.count(); i++) {
				consentCheckbox.nth(i).click();
			}
		}

		Locator agreeRadio = page.locator("input[type='radio'][data-option='agree'] +label");
		if (agreeRadio.count() > 0 && agreeRadio.isVisible()) {
			agreeRadio.click();
//			System.out.println("'I Agree' radio button clicked.");

		} else {
//			System.out.println("'I Agree' radio button not found or not visible.");
		}

		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				continueBtn.first().click();
				page.waitForTimeout(3000);
			} catch (Exception e) {

			}
		}
	}

	// ===================================================================
	public static void signature(Page page) throws InterruptedException {
		Locator canvas = page.locator("//canvas[@id='ctlSignature']");
		canvas.waitFor();

		BoundingBox box = canvas.boundingBox();
		if (box != null) {
			double startX = box.x + box.width / 4;
			double startY = box.y + box.height / 2;

			page.mouse().move(startX, startY);
			page.mouse().down();

			for (int i = 0; i < 60; i++) {
				double x = startX + i;
				double y = startY + Math.sin(i * 0.2) * 10;
				page.mouse().move(x, y);
				Thread.sleep(5);
			}

			page.mouse().up();
		} else {
//			System.out.println("Canvas not found or bounding box unavailable.");
		}
		pageLoader(page);
	}

	public static void handleProviderLogic(Page page, XSSFSheet dash, int i) {
		Locator providerLocator = page
				.locator("(//div[@class='col-md-6 col-12']//div[@class='flex flex-col gap-2']/span)[1]");
		providerLocator.waitFor();

		String provName = providerLocator.textContent().trim();
//		System.out.println("Detected Provider Name: " + provName);

		String staffName;
		switch (provName) {
		case "Dr. Adriel Tandy":
			staffName = "JAMIE OSHEA";
			break;
		case "Dr. Gustova Lopez, MD":
			staffName = "CAMERON JONES";
			break;
		case "Dr. Killian Drain":
			staffName = "TRACY SMITH";
			break;
		case "Dr. Enrique Widmark M":
			staffName = "DREW RICHEY";
			break;
		default:
			staffName = null;
			break;
		}
		if (staffName != null) {
			dash.getRow(1).createCell(5).setCellValue(provName);
			dash.getRow(1).createCell(4).setCellValue(staffName);
//			System.out.println("Updated provider/staff in Excel sheet (in-memory).");
		} else {
//			System.out.println("⚠️ Unknown provider name, no staff assigned.");
		}
	}

	public String validateStatuses(String json) throws Exception {
		try {
			ObjectMapper mapper = new ObjectMapper();
			JsonNode root = mapper.readTree(json);
			Map<String, List<String>> statusSummary = new LinkedHashMap<>();

			collectStatus("root", root, statusSummary);

			StringBuilder summaryBuilder = new StringBuilder();
			summaryBuilder.append("\n");

			for (Map.Entry<String, List<String>> entry : statusSummary.entrySet()) {
				String section = entry.getKey();
				String statuses = entry.getValue().toString();
				boolean equals = statuses.equals("[null]");
				if (equals==true) {
					statuses="[updated]";
				}

				if (statuses.isEmpty() || statuses.contains(" Pharmacy emr primary ID not found")) {
					summaryBuilder.append("&#10060;<b></b> ").append(section).append(String.join(", ", statuses))
							.append("\n");
//	                System.out.println(statuses);
				} else {
					summaryBuilder.append("&#9989;<b></b> ").append(section).append(" — ")
							.append(String.join(", ", statuses)).append("\n");
//	                System.out.println(statuses);
				}
			}

			return summaryBuilder.toString();

		} catch (Exception e) {
			throw new Exception("Custom error message", e);
		}
	}

	private void collectStatus(String path, JsonNode node, Map<String, List<String>> summary) {
		if (node.isObject()) {
			ObjectNode obj = (ObjectNode) node;
			JsonNode statusNode = obj.get("status");

			if (statusNode != null) {
				String statusText = statusNode.isNull() ? "null" : statusNode.asText();
				addStatus(summary, getTopSectionName(path), statusText);
			}

			for (Iterator<Map.Entry<String, JsonNode>> it = obj.fields(); it.hasNext();) {
				Map.Entry<String, JsonNode> entry = it.next();
				collectStatus(path + " > " + entry.getKey(), entry.getValue(), summary);
			}

		} else if (node.isArray()) {
			ArrayNode arr = (ArrayNode) node;
			if (arr.isEmpty()) {
				addStatus(summary, getTopSectionName(path), "[empty]");
			} else {
				for (int i = 0; i < arr.size(); i++) {
					collectStatus(path + "[" + i + "]", arr.get(i), summary);
				}
			}
		}
	}

	private void addStatus(Map<String, List<String>> summary, String section, String status) {
		summary.computeIfAbsent(section, k -> new ArrayList<>()).add(status);
	}

	private String getTopSectionName(String path) {
		String[] parts = path.split(">");
		return parts.length >= 2 ? parts[1].trim() : path;
	}

}
