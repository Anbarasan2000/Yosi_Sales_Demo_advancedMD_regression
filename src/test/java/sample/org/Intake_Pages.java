package sample.org;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import com.microsoft.playwright.ElementHandle;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.BoundingBox;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

public class Intake_Pages {

	@SuppressWarnings("deprecation")
	public static void patientVerification(Page page, String dob) throws Exception {

		try {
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

			Response response = page.waitForResponse(
					responseObj -> responseObj.url().contains("verification.php") && responseObj.status() == 200,
					() -> {
						page.locator("button[type='submit']").click();
					});
			if (response.status() != 200) {
				System.out.println("Status Code: " + response.status());
				System.out.println("Response Body: " + response.text());
			}

		} catch (Exception ignored) {
			throw new Exception(ignored);
		}
	}

	public static Map<String, String> processPageForm(Page page, String pagename) throws Exception {
		intake_pageLoading.pageLoader(page);
		Map<String, String> formValues = new LinkedHashMap<>();

		try {
			question_Types.handleRadioButtons(page, formValues);
			question_Types.handleDropdowns(page, formValues);
			question_Types.handleFileUploads(page, formValues);
			question_Types.handleTextInputs(page, formValues);
			question_Types.handleSubmit(page, pagename);

			System.out.println("=== " + pagename + " ===");
			formValues.forEach((k, v) -> System.out.println("Question Name : " + k + " | Value: " + v));

		} catch (Exception e) {
			System.out.println(pagename + " throws an Exception : " + e);
		}
		return formValues;
	}

	@SuppressWarnings("deprecation")
	public static Map<String, String> Insurance(Page page, String pagename, int insuranceCount) throws Exception {
		intake_pageLoading.pageLoader(page);

		Map<String, String> filled = new LinkedHashMap<>();

//1.0 ----- Click "Yes" to Add Insurance (assume radio button)
		Locator yesRadio = page.locator(
				"form[class='container page-form activeform'] div:not(.hide) section:not(.hide) div.form-group input[type='radio'][value='Y']");
		if (yesRadio.count() > 0) {
			Locator yesLabel = page.locator("label[for='" + yesRadio.first().getAttribute("id") + "']");
			yesLabel.click();
			intake_pageLoading.pageLoader(page);
		}

//1.1 ------ Select "Selfpay" if dropdown exists or Random 
		Locator select2Trigger = page.locator(
				"form[class='container page-form activeform'] div:not(.hide) section:not(.hide) div.form-group span.select2-selection");

		if (select2Trigger.count() > 0) {
			select2Trigger.first().click();

			Locator options = page.locator("ul.select2-results__options li");
			options.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

			Locator selfOption = options.filter(new Locator.FilterOptions().setHasText("Self"));

			String selectedValue;

			if (selfOption.count() > 0) {
				selfOption.first().click();
				selectedValue = "Self";
			} else {
				int optionCount = options.count();
				if (optionCount > 0) {
					int randomIndex = new Random().nextInt(optionCount);
					Locator randomOption = options.nth(randomIndex);
					selectedValue = randomOption.textContent().trim();
					randomOption.click();
				} else {
					throw new RuntimeException("relationship to insurance holder No options available to choose from.");
				}
			}

			filled.put("Insurance Type", selectedValue);
			intake_pageLoading.pageLoader(page);
		}

//1.3 ----- Upload front and back images
		List<String> paths = List.of(
				"C:\\Users\\Anbarasan\\eclipse-workspace\\Patient_Intake_Process\\InsuranceFiles\\Insurance.jpg",
				"C:\\Users\\Anbarasan\\eclipse-workspace\\Patient_Intake_Process\\InsuranceFiles\\insuranceBack.jpg");
		Locator fileInputs = page.locator(
				"form[class='container page-form activeform'] div:not(.hide) section:not(.hide) div.form-group input[type='file']:not([id='input-image'])");

		for (int i = 0; i < Math.min(fileInputs.count(), paths.size()); i++) {
			Locator fileInput = fileInputs.nth(i);
			fileInput.setInputFiles(Paths.get(paths.get(i)));
			;
			filled.put("Insurance Image [file" + (i + 1) + "]", paths.get(i));

//1.4 ---- OCR modal wait/click
			Locator modal = page.locator("div.common-action-btn.save-modal");

			modal.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(5000));
			Thread.sleep(2000);
			modal.click();
			Thread.sleep(3000);
			Locator popup = page.locator("div[class='modal p-2 fade show'] div div[class='small pb-2']");
			try {
				popup.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(25000));
			} catch (Exception e) {
				System.out.println("OCR popup did not close in time: " + e.getMessage());
			}
			Thread.sleep(2000);
		}
		Thread.sleep(10000);

//1.5 ----- Radio button 
		Locator radios;
		Map<String, List<Locator>> groupedRadios = new HashMap<>();
		Set<String> processedGroups = new HashSet<>();

		do {
			radios = page.locator(
					"form[class='container page-form activeform'] section:not(.hide) div div:not(.hide) div [type='radio']");

			// Re-group every iteration to catch dynamically shown radios
			groupedRadios.clear();
			for (int i = 0; i < radios.count(); i++) {
				Locator radio = radios.nth(i);
				String name = radio.getAttribute("name");
				if (name != null && !name.trim().isEmpty()) {
					groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
				}
			}

			@SuppressWarnings("unused")
			boolean newRadioSelected = false;

			for (Map.Entry<String, List<Locator>> group : groupedRadios.entrySet()) {
				String groupName = group.getKey();
				if (processedGroups.contains(groupName))
					continue;

				List<Locator> groupRadios = group.getValue();
				Locator selectedRadio = null;

				// Check if any radio is already selected
				for (Locator radio : groupRadios) {
					if ("true".equalsIgnoreCase(radio.getAttribute("checked")) || radio.isChecked()) {
						selectedRadio = radio;
						break;
					}
				}

				if (selectedRadio == null) {
					// Default to value "yes" if available
					for (Locator radio : groupRadios) {
						if ("yes".equalsIgnoreCase(radio.getAttribute("value"))) {
							selectedRadio = radio;
							break;
						}
					}
					// Fallback to random
					if (selectedRadio == null && !groupRadios.isEmpty()) {
						selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
					}

					// Click to select if not already selected
					if (selectedRadio != null) {
						String radioId = selectedRadio.getAttribute("id");
						if (radioId != null && !radioId.isEmpty()) {
							Locator label = page.locator("label[for='" + radioId + "']");
							label.scrollIntoViewIfNeeded();
							label.click();
						} else {
							selectedRadio.scrollIntoViewIfNeeded();
							selectedRadio.click();
						}

						newRadioSelected = true; // Mark that something was selected in this pass
					}
				}

				// Save selected value
				if (selectedRadio != null) {
					filled.put("Radio Group: " + groupName, selectedRadio.getAttribute("value"));
				}

				processedGroups.add(groupName);
			}

			// Repeat if new radios might have appeared
		} while (groupedRadios.size() > processedGroups.size());

//1.6 ---- Dropdowns		
		Set<String> processedDropdowns = new HashSet<>();
		Random random = new Random();

		while (true) {
			Locator selects = page.locator(
					"form[class='container page-form activeform'] section:not(.hide) div div:not(.hide) select");

			int totalSelects = selects.count();
			boolean newDropdownSelected = false;

			for (int i = 0; i < totalSelects; i++) {
				Locator currentSelect = selects.nth(i);
				String name = currentSelect.getAttribute("name");
				String uniqueId = name != null ? name : "index_" + i;

				if (processedDropdowns.contains(uniqueId)) {
					continue;
				}

				// Check current selected option
				String selectedOption = currentSelect.inputValue();

				if (selectedOption != null && !selectedOption.trim().isEmpty()) {
					Locator selectedOptionLocator = currentSelect.locator("option[selected]");
					String labelText = selectedOptionLocator.count() > 0
							? selectedOptionLocator.first().textContent().trim()
							: selectedOption;

					filled.put("Dropdown: " + uniqueId, labelText);
				} else {
					// Get list of available options
					List<String> options = new ArrayList<>();
					int optionCount = currentSelect.locator("option").count();

					for (int j = 0; j < optionCount; j++) {
						String optionText = currentSelect.locator("option").nth(j).textContent().trim();
						if (!optionText.isEmpty()) {
							options.add(optionText);
						}
					}

					if (!options.isEmpty()) {
						Optional<String> selfOption = options.stream().filter(opt -> opt.equalsIgnoreCase("Self"))
								.findFirst();

						String selected = selfOption.orElseGet(() -> options.get(random.nextInt(options.size())));
						currentSelect.selectOption(new SelectOption().setLabel(selected));

						filled.put("Dropdown: " + uniqueId, selected);
						newDropdownSelected = true;
					}
				}

				processedDropdowns.add(uniqueId);
			}

			// Break if no new dropdowns appeared
			if (!newDropdownSelected && processedDropdowns.size() >= selects.count()) {
				break;
			}
		}

//1.7 ----- Fill Text Remaining Fields
		Locator inputs = page.locator(
				"form[class='container page-form activeform'] div:not(.hide) section:not(.hide) div.form-group input[data-labelname]");
		for (int i = 0; i < inputs.count(); i++) {
			Locator input = inputs.nth(i);
			String key = input.getAttribute("data-labelname");
			if (key == null || key.isEmpty())
				continue;

			String existing = input.inputValue().trim();
			if (!existing.isEmpty()) {
				filled.put(key, existing);
				continue;
			}

			String type = input.getAttribute("type");
			String placeholder = input.getAttribute("placeholder");
			String valueToFill = null;

			switch (type.toLowerCase()) {
			case "email":
				valueToFill = "test@example.com";
				break;
			case "text":
				if (key.contains("Policy") || key.contains("First") || key.contains("Last") || key.contains("Address")
						|| key.contains("City") || key.isEmpty() || key.contains("id") || key.contains("ID")
						|| key.contains("Group"))
					valueToFill = key + "_Test";
				break;
			case "tel":
				if ("MM/DD/YYYY".equalsIgnoreCase(placeholder)) {
					input.type("10/10/1990");
//					page.keyboard().press("Escape");
					Thread.sleep(500);
					page.waitForTimeout(500);
				} else if ("Zip".equalsIgnoreCase(key)) {
					valueToFill = "12345";
				}
				break;
			}

			if (valueToFill != null) {
				try {
					input.fill(valueToFill);
					filled.put(key, valueToFill);
				} catch (Exception e) {
					System.out.println("Unable to fill " + key + ": " + e.getMessage());
				}
			}
		}

//1.8 ----- Click Continue
		Locator continueBtn = page.locator("form.container.page-form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			continueBtn.first().click(new Locator.ClickOptions().setForce(true));
			page.waitForTimeout(3000);
			Locator popup = page.locator("div[class='modal p-2 fade show'] div div[class='small pb-2']");
			try {
				popup.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN).setTimeout(25000));
			} catch (Exception e) {
				System.out.println("OCR popup did not close in time: " + e.getMessage());
			}
			Thread.sleep(3000);
		}

//1.9 ------ Check for RTE error
		Locator rteError = page.locator(
				"form[class='container page-form activeform'] div:not(.hide) p[class='error_subline mt-3 mb-1'] p");
		if (rteError.count() == 1) {
			System.out.println(
					"RTE Error: " + rteError.textContent().trim() + "RTE Failed Change the policy holder name");
			Thread.sleep(2000);
			Locator name = page.locator(
					"form[class='container page-form activeform'] div:not(.hide) section:not(.hide) div.form-group [data-labelname='Policy Holder First Name']");
			name.clear();
			name.type("Jennifer");
			Locator last = page.locator(
					"form[class='container page-form activeform'] div:not(.hide) section:not(.hide) div.form-group [data-labelname='Policy Holder Last Name']");
			last.clear();
			last.type("smith");
			Locator dob = page.locator(
					"form[class='container page-form activeform'] div:not(.hide) section:not(.hide) div.form-group input[data-labelname='Policy Holder DOB']");
			ElementHandle dobHandle = dob.elementHandle(); // ✅ convert Locator to ElementHandle

			page.evaluate("input => { " + "input.value = '03/16/1978';"
					+ "input.dispatchEvent(new Event('input', { bubbles: true }));"
					+ "input.dispatchEvent(new Event('change', { bubbles: true }));"
					+ "input.dispatchEvent(new Event('blur', { bubbles: true }));" + "}", dobHandle);

			continueBtn.first().click(new Locator.ClickOptions().setForce(true));
			page.waitForTimeout(3000);
			intake_pageLoading.poploader(page);

			if (rteError.count() == 1) {

				throw new Exception("RTE Didn't Passed: " + rteError.textContent().trim());
			}

		} else {

			System.out.println("RTE Not Running....");
//			throw new Exception("RTE Not Running....");

		}

//1.10 ----- Modal asking "Add Another Insurance?"
		Locator modal = page.locator("div[class='modal fade show'] div.common-modal");
		if (modal.count() > 0 && modal.isVisible()) {
			page.waitForSelector(".common-loader",
					new Page.WaitForSelectorOptions().setState(WaitForSelectorState.DETACHED).setTimeout(10000));

			if (insuranceCount < 2) {
				// ✅ Click YES to add one more insurance
				Locator yesBtn = page.locator("label[for='more_ins_yes']");
				if (yesBtn.count() > 0) {

					yesBtn.click();
					page.waitForTimeout(3000);
					intake_pageLoading.pageLoader(page);

					Map<String, String> secondary = Insurance(page, pagename + " (Secondary)", insuranceCount + 1);
					filled.putAll(secondary);
				}
			} else {
				// ✅ Click NO if already added 2
				Locator noBtn = page.locator("label[for='more_ins_no']");
				if (noBtn.count() > 0) {

					noBtn.click();
					page.waitForTimeout(2000);
					intake_pageLoading.pageLoader(page);
				}
			}
		} else {
			System.out.println("Insurance modal not found. Count: " + modal.count());
		}

//1.11 ------ Final Summary
		System.out.println("\n=== " + pagename + " Summary ===");
		filled.forEach((k, v) -> System.out.println("Question Name : '" + k + "', Value: '" + v + "'"));

//		System.in.read();
		return filled;
	}

	@SuppressWarnings({ "deprecation", "unused" })
	public static Map<String, String> Gurantor(Page page, String pagename) throws Exception {
		intake_pageLoading.pageLoader(page);

		Map<String, String> filledFields = new LinkedHashMap<>();
		Locator formGroups = page.locator("section:not(.hide) div.form-group");

		for (int ij = 0; ij < formGroups.count(); ij++) {
			Locator group = formGroups.nth(ij);

			// Get question label
			Locator labelLocator = group.locator("label").first();
			if (labelLocator.count() == 0) {
				continue;
			}

			String question = labelLocator.textContent().trim();
			if (question.isEmpty()) {
				Locator hiddenLabel = group.locator("input.sectionfieldname");
				if (hiddenLabel.count() > 0)
					question = hiddenLabel.first().getAttribute("value");
			}
			if (question == null || question.isEmpty()) {
				question = "Unknown Field " + ij; // fallback label to avoid empty keys
			}

			// Helper to safely add to map avoiding duplicate keys
			final String labelKey = question;
			String uniqueLabel = labelKey;
			int duplicateCount = 1;
			while (filledFields.containsKey(uniqueLabel)) {
				uniqueLabel = labelKey + " (" + duplicateCount + ")";
				duplicateCount++;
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
					Optional<String> selfOption = options.stream().filter(opt -> opt.equalsIgnoreCase("Self"))
							.findFirst();
					selected = selfOption.orElseGet(() -> options.get(new Random().nextInt(options.size())));

					select.selectOption(new SelectOption().setLabel(selected));
					filledFields.put(uniqueLabel, selected);
//					System.out.println("Dropdown filled: Label: '" + uniqueLabel + "', Value: '" + selected + "'");
				}
				continue;
			}

			// Radio buttons
			Locator radios = group.locator("input[type='radio']");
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
					String groupName = groupradio.getKey();
					List<Locator> groupRadios = groupradio.getValue();

					boolean alreadySelected = false;
					Locator selectedRadio = null;

					for (Locator radio : groupRadios) {
						boolean checked = Boolean.parseBoolean(radio.evaluate("el => el.checked").toString());
						if (checked) {
							alreadySelected = true;
							break;
						}
					}
					if (alreadySelected) {
						continue;
					}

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

					String selectedValue = selectedRadio.getAttribute("value");
					String radioId = selectedRadio.getAttribute("id");

					if (radioId != null && !radioId.isEmpty()) {
						Locator label = page.locator("label[for='" + radioId + "']");
						if (label.count() > 0) {
							label.scrollIntoViewIfNeeded();
							label.click();
						} else {
							selectedRadio.scrollIntoViewIfNeeded();
							selectedRadio.click();
						}
					} else {
						selectedRadio.scrollIntoViewIfNeeded();
						selectedRadio.click();
					}

					// Handle duplicate keys safely here too
					String radioLabel = groupName;
					String uniqueRadioLabel = radioLabel;
					int dupCount = 1;
					while (filledFields.containsKey(uniqueRadioLabel)) {
						uniqueRadioLabel = radioLabel + " (" + dupCount + ")";
						dupCount++;
					}
					filledFields.put(uniqueRadioLabel, selectedValue);
//					System.out.println("Radio filled: Label: '" + uniqueRadioLabel + "', Value: '" + selectedValue + "'");
				}
			}

			// Input Fields
			Locator input = group.locator("input[data-labelname]");
			if (input.count() > 0) {
				Locator field = input.first();
				String type = field.getAttribute("type");
				String placeholder = field.getAttribute("placeholder");
				String dataLabel = field.getAttribute("data-labelname");
				String datavalue = field.getAttribute("value");

				String valueToFill = null;
				boolean isEmpty = field.inputValue().trim().isEmpty();

				String labelForInput = (dataLabel != null && !dataLabel.isEmpty()) ? dataLabel : question;
				String uniqueInputLabel = labelForInput;
				int dupCountInput = 1;
				while (filledFields.containsKey(uniqueInputLabel)) {
					uniqueInputLabel = labelForInput + " (" + dupCountInput + ")";
					dupCountInput++;
				}

				if ("email".equalsIgnoreCase(type)) {
					valueToFill = "test@example.com";

				} else if ("text".equalsIgnoreCase(type) && isEmpty) {
					valueToFill = labelForInput;

				} else if ("tel".equalsIgnoreCase(type)) {
					if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
						field.type("10/10/1990");
//						page.keyboard().press("Escape");
						Thread.sleep(500);
						filledFields.put(uniqueInputLabel, "10/10/1990");
						continue;
					} else if (dataLabel.contains("SSN")) {
						valueToFill = "111111111";
					} else if (dataLabel.contains("Zip")) {
						valueToFill = "12345";
					} else if (dataLabel.contains("City") && isEmpty) {
						valueToFill = "Schenectady";
					} else if (dataLabel.contains("State") && isEmpty) {
						valueToFill = "NY";
					} else if (dataLabel.contains("Mobile") || "Home Phone".equals(dataLabel)
							|| "Work Phone".equals(dataLabel)) {
						valueToFill = "9999999999";
					}

				}

				if (valueToFill != null && isEmpty) {
					try {
						field.fill(valueToFill);
						filledFields.put(uniqueInputLabel, valueToFill);
//						System.out.println("Input filled: Label: '" + uniqueInputLabel + "', Value: '" + valueToFill + "'");
					} catch (Exception e) {
						System.out.println("Failed to fill input field '" + uniqueInputLabel + "': " + e.getMessage());
					}
				} else {
					filledFields.put(uniqueInputLabel, valueToFill);
//					System.out.println("Input filled: Label: '" + uniqueInputLabel + "', Value: '" + datavalue + "'");
				}

				String finalValue = field.inputValue().trim();
				filledFields.put(dataLabel, finalValue);
			}
		}

		// Print all label-value pairs
		System.out.println("\n=== " + pagename + " ===");
		filledFields.forEach(
				(label, value) -> System.out.println("Question Name : '" + label + "', Value: '" + value + "'"));

		// Click Continue button to navigate to next page
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				intake_pageLoading.pageLoader(page);
				Response response = page.waitForResponse(
						responseObj -> responseObj.url().contains("apifunction.php") && responseObj.status() == 200,
						() -> {
							continueBtn.first().click();
						});
				System.out.println("Status Code: " + response.status());
				System.out.println("Response Body: " + response.text());

//				continueBtn.first().click();
				page.waitForTimeout(3000);
				intake_pageLoading.pageLoader(page);
			} catch (Exception e) {
				System.out.println("Continue button failed");
				throw new Exception(e);
			}
		}
		return filledFields;
	}

	public static Map<String, String> CareTeam(Page page, String pagename) throws Exception {
		intake_pageLoading.pageLoader(page);

		// Map to store label + selected value
		Map<String, String> filledValues = new LinkedHashMap<>();

		Locator formGroups = page.locator("section:not(.hide) div.form-group");

		for (int ij = 0; ij < formGroups.count(); ij++) {
			Locator group = formGroups.nth(ij);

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

				try {
					select2Span.click();

					Locator inputBox = page.locator("input.select2-search__field");
					inputBox.waitFor();

					String searchTerm = "Sam"; // default
					if (label != null && label.toLowerCase().contains("pharmacy")) {
						searchTerm = "Dua";
					}

					inputBox.fill(searchTerm);
					page.waitForTimeout(3000);

					Locator options = page.locator(".select2-results__option:not([title='zipcode'])");
					int optionCount = options.count();

					String selectedValue = null;
					if (optionCount > 1) {
						selectedValue = options.nth(1).textContent().trim();
						options.nth(1).click();
					} else if (optionCount > 0) {
						selectedValue = options.first().textContent().trim();
						options.first().click();
					}

					if (label != null && selectedValue != null) {
						filledValues.put(label, selectedValue);
					} else if (question != null && selectedValue != null) {
						filledValues.put(question, selectedValue);
					}

				} catch (Exception e) {
					System.out.println("[Select2] Failed to process: " + label + " - " + e.getMessage());
				}
			}
		}

		// ✅ Print summary of label-value pairs
		System.out.println("=== " + pagename + " ===");
		filledValues.forEach(
				(label, value) -> System.out.println("Question Name : '" + label + "', Value: '" + value + "'"));

		// Continue button
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				intake_pageLoading.pageLoader(page);
				Response response = page.waitForResponse(
						responseObj -> responseObj.url().contains("apifunction.php") && responseObj.status() == 200,
						() -> {
							continueBtn.first().click();
						});
				System.out.println("Status Code: " + response.status());
				System.out.println("Response Body: " + response.text());

//				continueBtn.first().click();
				page.waitForTimeout(3000);
				intake_pageLoading.pageLoader(page);
			} catch (Exception e) {
				throw new Exception(e);
			}
		}

		return filledValues;
	}

	public static Map<String, String> healthHistoryAuto(Page page, String pagename) throws Exception {
		Map<String, String> filledValues = new LinkedHashMap<>();

		page.waitForSelector("span#page_sub_head");
		String pageSubHead = page.locator("span#page_sub_head").textContent().trim();
		System.out.println(pageSubHead);

		if (pageSubHead.contains("- Past medical conditions (1/3)")) {
			for (int i1 = 0; i1 < 3; i1++) {
				try {
					intake_pageLoading.pageLoader(page);

					// ✅ Click all 'Yes' buttons under health sections
					Locator yesButtons = page.locator("//div[contains(@data-accessname,'_conditions') or "
							+ "contains(@data-accessname,'allergies') or "
							+ "contains(@data-accessname,'family_history') or "
							+ "contains(@data-accessname,'medications') or "
							+ "contains(@data-accessname,'surgeries')]//strong[contains(text(),'Yes')]");

					for (int i = 0; i < yesButtons.count(); i++) {
						Locator yes = yesButtons.nth(i);
						yes.scrollIntoViewIfNeeded();

						String label = "Yes Option #" + (i + 1);
						try {
							Locator container = yes.locator("xpath=ancestor::div[@data-accessname]");
							String context = container.getAttribute("data-accessname");
							if (context != null && !context.trim().isEmpty()) {
								label = context;
							}
						} catch (Exception e) {
							throw new Exception(e);
						}

						yes.click();
						page.waitForTimeout(1000);
						filledValues.put(label, "Yes");
					}

					// ✅ Fill Dropdowns
					Locator allDropdowns = page.locator("span[role='textbox']");
					for (int i = 0; i < allDropdowns.count(); i++) {
						Locator dropdown = allDropdowns.nth(i);
						String placeholder = dropdown.textContent().trim();

						if (placeholder.equalsIgnoreCase("Type to search or select from the list")
								|| placeholder.equalsIgnoreCase("Specify the severity of your allergic reaction.")
								|| placeholder.equalsIgnoreCase(
										"Click to select the family member's relationship with the patient")
								|| placeholder.equalsIgnoreCase("For example: 2 x day, 4 x day, Bedtime, etc.")) {

							dropdown.scrollIntoViewIfNeeded();
							dropdown.click();

							Locator searchBox1 = page.locator(
									"span[class='select2-search select2-search--dropdown'] input[type='search']");
							searchBox1.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
							searchBox1.fill("a");

							if (page.locator("ul[class='select2-results__options']").count() == 1) {
								String id = page.locator("ul[class='select2-results__options']").getAttribute("id");

								System.out.println(id);
								Locator options = page.locator("ul#" + id + " li.select2-results__option");
								options.first()
										.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

								if (options.count() > 0) {
									String selectedOption = options.first().textContent().trim();
									options.first().click();
									filledValues.put(placeholder, selectedOption);
									Thread.sleep(1000);
									page.locator("aside[class='col sidebar common-sidebar p-0']").click();
								}
							}
							Locator searchBox = page.locator(
									"span[class='select2-search select2-search--inline'] input[type='search']");
							if (searchBox.count() == 1) {
								searchBox.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
								searchBox.fill("a");
							}

							if (page.locator("ul.select2-results__options").count() == 1) {
								Locator dropdown1 = page.locator("ul.select2-results__options").first();
								String id1 = dropdown1.getAttribute("id");

								if (id1 != null && !id1.isEmpty()) {
									// Wait for options inside the dropdown
									Locator allOptions = page.locator("ul#" + id1 + " li.select2-results__option");
									allOptions.first().waitFor(
											new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

									// Select checkbox if available (multi-select)
									Locator checkboxes = allOptions.locator("input[type='checkbox']");
									if (checkboxes.count() > 0) {
										Locator firstItem = allOptions.first();
										String selectedOption = firstItem.innerText().trim(); // get visible text from
																								// <li>
										firstItem.click(); // click label or entire <li>
										filledValues.put(placeholder, selectedOption);

										Thread.sleep(5000);
									} else {
										// If no checkbox, it might be a single-select dropdown (just plain text)
										Locator firstItem = allOptions.first();
										String selectedOption = firstItem.innerText().trim();
										firstItem.click();
										filledValues.put(placeholder, selectedOption);

										Thread.sleep(500);
									}
								}
							}
							page.waitForTimeout(1000);
						}
					}

					// ✅ Click any visible 'Add' button
					Locator addButton = page.locator("div[data-type='form-submit']");
					if (addButton.count() > 0) {
						addButton.first().scrollIntoViewIfNeeded();
						addButton.first().scrollIntoViewIfNeeded();
						addButton.first().click();
						intake_pageLoading.pageLoader(page);
						page.waitForTimeout(2000);
					}

					// ✅ Click the Continue button
					Locator continueBtn = page.locator("//span[contains(.,'Continue')]");
					continueBtn.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
					continueBtn.first().click();
					intake_pageLoading.pageLoader(page);

				} catch (Exception e) {
					throw new Exception(e);
				}
			}

			intake_pageLoading.pageLoader(page);
			String pageSubHead1 = page.locator("span#page_sub_head").textContent().trim();

			if (pageSubHead1.equals("- Summary")) {
				Locator continueBtn1 = page.locator("//span[contains(.,'Continue')]");
				continueBtn1.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
				continueBtn1.first().click();
				intake_pageLoading.pageLoader(page);
			} else {
				throw new RuntimeException("Summary Page Not Found. Found text: " + pageSubHead1);
			}

		} else {
			page.waitForTimeout(5000);
			String pageSubHead1 = page.locator("span#page_sub_head").textContent().trim();

			if (pageSubHead1.equals("- Summary")) {
				Locator continueBtn = page.locator("//span[contains(.,'Continue')]");
				continueBtn.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
				Response response = page.waitForResponse(
						responseObj -> responseObj.url().contains("apifunction.php") && responseObj.status() == 200,
						() -> {
							continueBtn.first().click();
						});
				System.out.println("Status Code: " + response.status());
				System.out.println("Response Body: " + response.text());
				intake_pageLoading.pageLoader(page);
			} else {
				throw new RuntimeException("Summary Page Not Found. Found text: " + pageSubHead1);
			}
		}

		// ✅ Print summary of filled label + values
		System.out.println("=== " + pagename + " ===");
		filledValues.forEach(
				(label, value) -> System.out.println("Question Name : '" + label + "', Value: '" + value + "'"));

		return filledValues;
	}

	public static Map<String, String> ros(Page page, String pagename) throws Exception {

		// Map to store label and selected/filled value
		Map<String, String> filledValues = new LinkedHashMap<>();

		// 1. Radio Buttons
		intake_pageLoading.pageLoader(page);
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

			for (Map.Entry<String, List<Locator>> group : groupedRadios.entrySet()) {
				List<Locator> groupRadios = group.getValue();
				Locator selectedRadio = null;

				// Check if any radio is already selected
				for (Locator radio : groupRadios) {
					if ("true".equalsIgnoreCase(radio.getAttribute("checked")) || radio.isChecked()) {
						selectedRadio = radio;
						break;
					}
				}

				if (selectedRadio == null) {
					// Default to value "yes" if available
					for (Locator radio : groupRadios) {
						if ("yes".equalsIgnoreCase(radio.getAttribute("value"))) {
							selectedRadio = radio;
							break;
						}
					}
					// Fallback to random
					if (selectedRadio == null && !groupRadios.isEmpty()) {
						selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
					}

					// Click to select if not already selected
					if (selectedRadio != null) {
						String radioId = selectedRadio.getAttribute("id");
						if (radioId != null && !radioId.isEmpty()) {
							Locator label = page.locator("label[for='" + radioId + "']");
							label.scrollIntoViewIfNeeded();
							label.click();
						} else {
							selectedRadio.scrollIntoViewIfNeeded();
							selectedRadio.click();
						}
					}
				}

				// Save selected value
				if (selectedRadio != null) {
					filledValues.put("Radio Group: " + group.getKey(), selectedRadio.getAttribute("value"));
				}
			}
		}

		// Dropdowns (select)
		Locator select = page.locator("section:not(.hide) div.form-group select");
		if (select.count() > 0) {
			for (int i = 0; i < select.count(); i++) {
				Locator currentSelect = select.nth(i);

				// Check current selected option
				String selectedOption = currentSelect.inputValue(); // gives value of the selected <option>

				String label = currentSelect.getAttribute("name");
				if (selectedOption != null && !selectedOption.trim().isEmpty()) {
					// Get visible text of selected option
					Locator selectedOptionLocator = currentSelect.locator("option[selected]");
					String labelText = selectedOptionLocator.count() > 0
							? selectedOptionLocator.first().textContent().trim()
							: selectedOption;

					filledValues.put("Dropdown: " + label, labelText);
				} else {
					// Get options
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

						filledValues.put("Dropdown: " + label, selected);
					}
				}
			}
		}

		// 3. Text Inputs
		Locator inputs = page.locator("section:not(.hide) div.form-group input[data-labelname]");
		if (inputs.count() > 0) {
			for (int i = 0; i < inputs.count(); i++) {
				Locator inputField = inputs.nth(i);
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
						if ("text".equals(type) && isEmpty && !"City".equals(label1) && !"State".equals(label1)) {
							valueToFill = label1;
						} else if ("City".equalsIgnoreCase(label1)) {
							valueToFill = "Schenectady";
						} else if ("State".equalsIgnoreCase(label1)) {
							valueToFill = "NY";
						} else if ("text".equals(type)) {
							valueToFill = label1;
						}
						break;

					case "tel":
						if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
							field.fill("10/10/1990");
//							page.keyboard().press("Escape");
							Thread.sleep(500);
							page.waitForTimeout(500);
						} else if ("SSN".equalsIgnoreCase(label1)) {
							valueToFill = "111111111";
						} else if ("Zip Code".equalsIgnoreCase(label1)) {
							valueToFill = "10001";
						} else if (label1 != null && (label1.equalsIgnoreCase("Mobile Phone")
								|| label1.equalsIgnoreCase("Home Phone") || label1.equalsIgnoreCase("Work Phone"))) {
							valueToFill = "9172384712";
						} else if (label1 != null) {
							valueToFill = label1;
						}
						break;

					default:
						// no action
						break;
					}

					if (valueToFill != null && isEmpty) {
						try {
							field.fill(valueToFill);
							filledValues.put(label1, valueToFill);
						} catch (Exception e) {
							// ignore
						}
					}
				}
			}

			Locator continueBtn = page.locator("form.activeform button.submit_form")
					.filter(new Locator.FilterOptions().setHasText("Continue"));
			if (continueBtn.count() > 0) {
				try {
					Response response = page.waitForResponse(
							responseObj -> responseObj.url().contains("apifunction.php") && responseObj.status() == 200,
							() -> {
								continueBtn.first().click();
							});
					System.out.println("Status Code: " + response.status());
					System.out.println("Response Body: " + response.text());

//					continueBtn.first().click();
					intake_pageLoading.pageLoader(page);
					page.waitForTimeout(3000);
				} catch (Exception e) {
					throw new Exception(e);

				}
			}
		}

		// Print all collected label + values
		System.out.println("=== " + pagename + " ===");
		filledValues.forEach(
				(label, value) -> System.out.println("Question Name : '" + label + "', Value: '" + value + "'"));

		return filledValues;
	}

	@SuppressWarnings("deprecation")
	public static Map<String, String> Policy(Page page, String pagename) throws Exception {

		intake_pageLoading.pageLoader(page);
		Map<String, String> filledValues = new LinkedHashMap<>();

		// Radio Buttons
		Locator radios = page.locator("section:not(.hide) div.form-group input[type='radio']");
		if (radios.count() > 0) {
			Map<String, List<Locator>> groupedRadios = new HashMap<>();

			for (int i = 0; i < radios.count(); i++) {
				Locator radio = radios.nth(i);
				String name = radio.getAttribute("name");
				if (name != null && !name.trim().isEmpty()) {
					groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
				}
			}

			for (Map.Entry<String, List<Locator>> group : groupedRadios.entrySet()) {
				List<Locator> groupRadios = group.getValue();
				Locator selectedRadio = null;

				// Check if any radio is already selected
				for (Locator radio : groupRadios) {
					if ("true".equalsIgnoreCase(radio.getAttribute("checked")) || radio.isChecked()) {
						selectedRadio = radio;
						break;
					}
				}

				if (selectedRadio == null) {
					// Default to value "yes" if available
					for (Locator radio : groupRadios) {
						if ("yes".equalsIgnoreCase(radio.getAttribute("value"))) {
							selectedRadio = radio;
							break;
						}
					}
					// Fallback to random
					if (selectedRadio == null && !groupRadios.isEmpty()) {
						selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
					}

					// Click to select if not already selected
					if (selectedRadio != null) {
						String radioId = selectedRadio.getAttribute("id");
						if (radioId != null && !radioId.isEmpty()) {
							Locator label = page.locator("label[for='" + radioId + "']");
							label.scrollIntoViewIfNeeded();
							label.click();
						} else {
							selectedRadio.scrollIntoViewIfNeeded();
							selectedRadio.click();
						}
					}
				}

				// Save selected value
				if (selectedRadio != null) {
					filledValues.put("Radio Group: " + group.getKey(), selectedRadio.getAttribute("value"));
				}
			}
		}

		// Dropdowns (select)
		Locator select = page.locator("section:not(.hide) div.form-group select");
		if (select.count() > 0) {
			for (int i = 0; i < select.count(); i++) {
				Locator currentSelect = select.nth(i);

				// Check current selected option
				String selectedOption = currentSelect.inputValue(); // gives value of the selected <option>

				String label = currentSelect.getAttribute("name");
				if (selectedOption != null && !selectedOption.trim().isEmpty()) {
					// Get visible text of selected option
					Locator selectedOptionLocator = currentSelect.locator("option[selected]");
					String labelText = selectedOptionLocator.count() > 0
							? selectedOptionLocator.first().textContent().trim()
							: selectedOption;

					filledValues.put("Dropdown: " + label, labelText);
				} else {
					// Get options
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

						filledValues.put("Dropdown: " + label, selected);
					}
				}
			}
		}

		// Text Inputs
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
						if ("text".equals(type) && isEmpty && !"City".equals(label1) && !"State".equals(label1)) {
							valueToFill = label1;
						} else if ("City".equalsIgnoreCase(label1)) {
							valueToFill = "Schenectady";
						} else if ("State".equalsIgnoreCase(label1)) {
							valueToFill = "NY";
						} else if ("text".equals(type)) {
							valueToFill = label1;
						}
						break;

					case "tel":
						if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
							field.type("10/10/1990");
//							page.keyboard().press("Escape");
							Thread.sleep(500);
							page.waitForTimeout(500);
						} else if ("SSN".equalsIgnoreCase(label1)) {
							valueToFill = "111111111";
						} else if ("Zip Code".equalsIgnoreCase(label1)) {
							valueToFill = "10001";
						} else if ("tel".equals(type)) {
							valueToFill = "45";
						} else if (label1 != null && (label1.equalsIgnoreCase("Mobile Phone")
								|| label1.equalsIgnoreCase("Home Phone") || label1.equalsIgnoreCase("Work Phone"))) {
							valueToFill = "9999999999";
						} else if (isEmpty) {
							valueToFill = "01";
						}
						break;

					default:
						// no action
						break;
					}

					if (valueToFill != null && isEmpty) {
						try {
							field.fill(valueToFill);
							filledValues.put(label1, valueToFill);
						} catch (Exception e) {

						}
					}
				}
			}
		}

		// Consent checkboxes (label text used as keys)
		Locator consentCheckbox = page.locator("input[type='checkbox'] + label");
		if (consentCheckbox.count() > 0) {
			for (int i = 0; i < consentCheckbox.count(); i++) {
				Locator labelLocator = consentCheckbox.nth(i);
				String labelText = labelLocator.textContent().trim();
				labelLocator.click();
				filledValues.put(labelText, "checked");
			}
		}

		// 'I Agree' radio button label and value
		Locator agreeRadio = page.locator("input[type='radio'][data-option='agree'] + label");
		if (agreeRadio.count() > 0 && agreeRadio.isVisible()) {
			agreeRadio.click();
			filledValues.put("'I Agree' radio", "selected");
		}

		// Click Continue
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				Response response = page.waitForResponse(
						responseObj -> responseObj.url().contains("apifunction.php") && responseObj.status() == 200,
						() -> {
							continueBtn.first().click();
						});
				System.out.println("Status Code: " + response.status());
				System.out.println("Response Body: " + response.text());

				page.waitForTimeout(3000);
				intake_pageLoading.pageLoader(page);
			} catch (Exception e) {
				throw new Exception(e);

			}
		}

		// Print label + values
		System.out.println("=== " + pagename + " ===");
		filledValues.forEach(
				(label, value) -> System.out.println("Question Name : '" + label + "', Value: '" + value + "'"));

		return filledValues;
	}

	public static Map<String, String> signature(Page page, String pagename) throws Exception {
		Map<String, String> filledValues = new LinkedHashMap<>();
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

			page.locator("button[type='submit']").click();
		} else {
			throw new Exception("Canvas not found or bounding box unavailable.");
		}
		System.out.println(pagename);
		intake_pageLoading.pageLoader(page);
		return filledValues;

	}

	@SuppressWarnings({ "deprecation", "unused" })
	public static Map<String, String> Payment(Page page, String pagename) throws Exception {
		Map<String, String> filledValues = new LinkedHashMap<>();

		// Wait for the page to load
		intake_pageLoading.pageLoader(page);

		String otherAmountValue = null;
		String specialtyCopayValue = null;
		String eMRCopayValue = null;
		String pastDue = null;

		Locator amountTypes = page.locator("div.row.py-2.mx-0 > div.col-6");

		for (int i = 0; i < amountTypes.count(); i += 2) {
			Locator label = amountTypes.nth(i).locator("label.custom-control-label");
			String title = label.getAttribute("title").trim();

			Locator valueLabel = amountTypes.nth(i + 1).locator("label.common-display-content-normal");
			String amount = valueLabel.innerText().trim();

			filledValues.put(title, amount); // Optional: for logging or Excel export

			if ("Other amount".equals(title)) {
				otherAmountValue = amount;
			} else if ("Specialty Copay".equals(title)) {
				specialtyCopayValue = amount;
			} else if ("Copay".equals(title)) {
				eMRCopayValue = amount;
			} else if ("Pastdue".equals(title)) {
				eMRCopayValue = amount;
			}
		}


		// ✅ Validation: check each value separately
		if (otherAmountValue != null) {
			if (Patient_Intake_process.expectedOtherAmt.equals(otherAmountValue)) {
				System.out.println("Other amount is valid: " + otherAmountValue);
			} else {
				System.out.println("Other amount mismatch. Found: " + otherAmountValue);
				throw new Exception("Other amount does not match expected value!");
			}
		}

		if (specialtyCopayValue != null) {
			if (Patient_Intake_process.expectedSpecialityCopay.equals(specialtyCopayValue)) {
				System.out.println("Specialty Copay is valid: " + specialtyCopayValue);
			} else {
				System.out.println("Specialty Copay mismatch. Found: " + specialtyCopayValue);
				throw new Exception("Specialty Copay does not match expected value!");
			}
		}

		if (eMRCopayValue != null) {
			if (Patient_Intake_process.expectedEmrCopay.equals(eMRCopayValue)) {
				System.out.println("eMRCopayValue Copay is valid: " + eMRCopayValue);
			} else {
				System.out.println("eMRCopayValue  mismatch. Found: " + eMRCopayValue);
				throw new Exception("eMRCopayValue  does not match expected value!");
			}
		}
		if (pastDue != null) {
			if (Patient_Intake_process.expectedEmrCopay.equals(pastDue)) {
				System.out.println("pastDue is valid: " + pastDue);
			} else {
				System.out.println("pastDue mismatch. Found: " + pastDue);
				throw new Exception("pastDue does not match expected value!");
			}
		}

		// Look for "Pay Now" button
		Locator paymentButtons = page
				.locator("div.col-lg-12.col-md-12.px-0.mx-auto.d-flex.justify-content-between button");

		for (int j = 0; j < paymentButtons.count(); j++) {
			Locator button = paymentButtons.nth(j);
			String buttonText = button.textContent().trim();

			if (buttonText.equals("Pay Now")) {
				button.click();

				// Fill card details
				String cardName = "Anbu";
				String cardNumber = "4000000000000002";
				String expDate = "12/2029";
				String cvv = "123";

				page.locator("input[id='paymentform_namecard']").fill(cardName);
				filledValues.put("Cardholder Name", cardName);

				page.locator("input[id='paymentform_creditcard']").fill(cardNumber);
				filledValues.put("Card Number", cardNumber);

				page.locator("input[id='card_expdate']").fill(expDate);
				filledValues.put("Expiry Date", expDate);

				page.locator("input[id='cvv_number']").fill(cvv);
				filledValues.put("CVV", cvv);

				// Check the "Same address" checkbox
				page.locator("label[for='addresssame_access']").click();

				Locator addressLocator = page.locator("#paymentform_address");
				String addressText = addressLocator.textContent();

				if (addressText == null || addressText.trim().isEmpty()) {
					String address = "123 Main Street, Springfield";
					String zip = "10001";

					addressLocator.fill(address);
					filledValues.put("Billing Address", address);

					page.locator("#paymentform_zipcode").type(zip);
					filledValues.put("ZIP Code", zip);

					Thread.sleep(3000);
				}

				// Submit payment
				Response response1 = page.waitForResponse(
						resp -> resp.url().contains("paymentaction.php") && resp.status() == 200,
						() -> page.locator("button[name='submitpinfo']").click());

				System.out.println("Status Code: " + response1.status());
				System.out.println("Response Body: " + response1.text());

				intake_pageLoading.processing(page);
				intake_pageLoading.pageLoader(page);
				intake_pageLoading.paid(page);

				// Card On File Section
				Locator cardOnFileTab = page.locator("ul#menu li a[data-category='cardonfile']");
				if (cardOnFileTab.count() == 1) {
					Locator cardOptions = page.locator("button[data-value]");
					for (int k = 0; k < cardOptions.count(); k++) {
						Locator optionButton = cardOptions.nth(k);
						String optionText = optionButton.textContent().trim();

						if (optionText.equalsIgnoreCase("Continue to add your card on file")
								|| optionText.equalsIgnoreCase("No thanks, I don’t want to add my card on file")) {

							Response response = page.waitForResponse(
									resp -> resp.url().contains("paymentaction.php") && resp.status() == 200,
									() -> page.locator("button[data-value='A']").click());

							System.out.println("Status Code: " + response.status());
							System.out.println("Response Body: " + response.text());

							intake_pageLoading.pageLoader(page);
							intake_pageLoading.processing(page);
							break;
						}
					}
				} else {
					System.out.println("No Card On file");
				}

				// Exit after successful payment
				break;
			}
		}

		// Print and write to Excel
		System.out.println("=== " + pagename + " ===");
		filledValues.forEach(
				(label, value) -> System.out.println("Question Name : '" + label + "', Value: '" + value + "'"));

		return filledValues;
	}

	@SuppressWarnings("deprecation")
	public static Map<String, String> CConfile(Page page, String pagename) throws Exception {

		Map<String, String> filledValues = new LinkedHashMap<>();

		intake_pageLoading.pageLoader(page);
		intake_pageLoading.processing(page);

		Locator cconButton = page.locator("button[data-value='A']");
		if (cconButton.count() > 0) {
			cconButton.first().click();
			intake_pageLoading.pageLoader(page);
			intake_pageLoading.processing(page);
		} else {
			System.out.println("PayNow Button Not clicked");
		}

		Locator confirmButton = page.locator("button[data-value='A']");
		if (confirmButton.count() == 1) {
			confirmButton.first().click();
			intake_pageLoading.pageLoader(page);
			intake_pageLoading.processing(page);
		} else {
			System.out.println("Yes Button not clickable");
		}

		Locator addAmtInput = page.locator("input#maxamount:not([disabled])");

		if (addAmtInput.count() == 1) {
			addAmtInput.fill("1");
			filledValues.put("Payment Amount", "$1.00");

			page.locator("input[id='name_card']").fill("Anbu");
			filledValues.put("Cardholder Name", "Anbu");

			page.locator("input[id='card_number']").fill("4000000000000002");
			filledValues.put("Card Number", "4000000000000002");

			page.locator("input[id='card_expdate']").fill("12/2029");
			filledValues.put("Expiry Date", "12/2029");

			page.locator("input[id='cvv_number']").fill("123");
			filledValues.put("CVV", "123");

			page.locator("label[for='addresssame_access']").click();
			Thread.sleep(2000);

			Locator addressLocator = page.locator("#address");
			String addressText = addressLocator.textContent();
			if (addressText == null || addressText.trim().isEmpty()) {
				addressLocator.fill("123 Main Street, Springfield");
				filledValues.put("Billing Address", "123 Main Street, Springfield");

				Locator zipLocator = page.locator("#zip");
				zipLocator.clear();
				zipLocator.type("10001");
				filledValues.put("ZIP Code", "10001");
				Thread.sleep(3000);
			}

			page.locator("button[name='submitpinfo']").click();
			intake_pageLoading.pageLoader(page);
			CCsignature(page, pagename);
			intake_pageLoading.processing(page);

		} else if (page.locator("#max_amt b").count() == 1) {
			String maxAmt = page.locator("#max_amt b").textContent().trim();

			if ("$1".equals(maxAmt)) {
				filledValues.put("Payment Amount", "$1.00");

				page.locator("input[id='name_card']").fill("Anbu");
				filledValues.put("Cardholder Name", "Anbu");

				page.locator("input[id='card_number']").fill("4000000000000002");
				filledValues.put("Card Number", "4000000000000002");

				page.locator("input[id='card_expdate']").fill("12/2029");
				filledValues.put("Expiry Date", "12/2029");

				page.locator("input[id='cvv_number']").fill("123");
				filledValues.put("CVV", "123");

				page.locator("label[for='addresssame_access']").click();
				Thread.sleep(2000);

				Locator addressLocator = page.locator("#address");
				String addressText = addressLocator.textContent();
				if (addressText == null || addressText.trim().isEmpty()) {
					addressLocator.fill("123 Main Street, Springfield");
					filledValues.put("Billing Address", "123 Main Street, Springfield");

					Locator zipLocator = page.locator("#zip");
					zipLocator.clear();
					zipLocator.type("10001");
					filledValues.put("ZIP Code", "10001");
					Thread.sleep(3000);
				}

				page.locator("button[name='submitpinfo']").click();
				intake_pageLoading.pageLoader(page);
				CCsignature(page, pagename);
				intake_pageLoading.processing(page);
			} else {
				throw new Exception("Max Amount more or less than $1. Found: " + maxAmt);
			}
		}

		return filledValues;
	}

	public static Map<String, String> CCsignature(Page page, String pagename) throws Exception {
		Map<String, String> filledValues = new LinkedHashMap<>();

		Thread.sleep(5000);
		intake_pageLoading.pageLoader(page);
		intake_pageLoading.poploader(page);
		intake_pageLoading.processing(page);
		Locator canvas = page.locator("//canvas[@id='ctlSignature1']");
		canvas.waitFor();

		canvas.scrollIntoViewIfNeeded();
		page.waitForTimeout(2000);
		canvas.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

		Thread.sleep(5000);

		BoundingBox box = canvas.boundingBox();
		if (box == null) {
			throw new Exception("Canvas not found or bounding box unavailable.");
		}

		// Simulate drawing signature
		double startX = box.x + box.width / 4;
		double startY = box.y + box.height / 2;

		page.mouse().move(startX, startY);
		page.mouse().down();

		for (int i = 0; i < 60; i++) {
			double x = startX + i;
			double y = startY + Math.sin(i * 0.2) * 10;
			page.mouse().move(x, y);
			page.waitForTimeout(5);
		}

		page.mouse().up();

		// Try to click the appropriate "Continue"/Submit button
		Thread.sleep(2000);
		Locator submitBtn = page.locator("button[type='submit']");
		Locator altSubmitBtn = page.locator("div.row.form-footer.mx-auto.w-100 button[type='button']");

		if (submitBtn.count() == 1) {
			submitBtn.first().click();
		} else if (altSubmitBtn.count() > 0) {
			altSubmitBtn.first().click();
		} else {
			throw new Exception("No submit button found.");
		}

		System.out.println("Signature submitted on page: " + pagename);

		intake_pageLoading.pageLoader(page);
		intake_pageLoading.processing(page);// Assumes you have a method that waits for page load or progress

		return filledValues;
	}

	public static Map<String, String> thankyou(Page page, String pagename) throws InterruptedException {
		Map<String, String> filledValues = new LinkedHashMap<>();
		System.out.println(pagename + "Intake Page Completed");
		return filledValues;
	}

}
