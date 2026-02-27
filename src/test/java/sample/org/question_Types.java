package sample.org;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.SelectOption;
import com.microsoft.playwright.options.WaitForSelectorState;

public class question_Types {

	@SuppressWarnings({ "unchecked", "rawtypes" })
	static void handleRadioButtons(Page page, Map<String, String> formValues) {
		Locator radios;
		Map<String, List<Locator>> groupedRadios = new HashMap();
		Set<String> processedGroups = new HashSet<>();

		do {
			radios = page.locator(
					"form[class='container page-form activeform'] section:not(.hide) div div:not(.hide) div [type='radio']");
			groupedRadios.clear();

			for (int i = 0; i < radios.count(); i++) {
				Locator radio = radios.nth(i);
				String name = radio.getAttribute("data-labelname");
				if (name != null && !name.trim().isEmpty()) {
					groupedRadios.computeIfAbsent(name, k -> new ArrayList<>()).add(radio);
				}
			}

			for (Map.Entry<String, List<Locator>> group : groupedRadios.entrySet()) {
				String groupName = group.getKey();
				if (processedGroups.contains(groupName))
					continue;

				List<Locator> groupRadios = group.getValue();
				Locator selectedRadio = groupRadios.stream()
						.filter(r -> "true".equalsIgnoreCase(r.getAttribute("checked")) || r.isChecked()).findFirst()
						.orElse(null);

				if (selectedRadio == null) {
					selectedRadio = groupRadios.stream().filter(r -> "yes".equalsIgnoreCase(r.getAttribute("value")))
							.findFirst().orElse(null);
					if (selectedRadio == null && !groupRadios.isEmpty()) {
						selectedRadio = groupRadios.get(new Random().nextInt(groupRadios.size()));
					}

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

				if (selectedRadio != null) {
					formValues.put("Radio Group: " + groupName, selectedRadio.getAttribute("value"));
				}
				processedGroups.add(groupName);
			}
		} while (groupedRadios.size() > processedGroups.size());
	}

	static void handleDropdowns(Page page, Map<String, String> formValues) {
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

				if (processedDropdowns.contains(uniqueId))
					continue;

				String selectedOption = currentSelect.inputValue();
				if (selectedOption != null && !selectedOption.trim().isEmpty()) {
					Locator selectedOptionLocator = currentSelect.locator("option[selected]");
					String labelText = selectedOptionLocator.count() > 0
							? selectedOptionLocator.first().textContent().trim()
							: selectedOption;
					formValues.put("Dropdown: " + uniqueId, labelText);
				} else {
					List<String> options = new ArrayList<>();
					int optionCount = currentSelect.locator("option").count();
					for (int j = 0; j < optionCount; j++) {
						String optionText = currentSelect.locator("option").nth(j).textContent().trim();
						if (!optionText.isEmpty())
							options.add(optionText);
					}

					if (!options.isEmpty()) {
						java.util.Optional<String> selfOption = options.stream()
								.filter(opt -> opt.equalsIgnoreCase("Self")).findFirst();
						String selected = selfOption.orElseGet(() -> options.get(random.nextInt(options.size())));
						currentSelect.selectOption(new SelectOption().setLabel(selected));
						formValues.put("Dropdown: " + uniqueId, selected);
						newDropdownSelected = true;
					}
				}
				processedDropdowns.add(uniqueId);
			}
			if (!newDropdownSelected && processedDropdowns.size() >= selects.count())
				break;
		}
	}

	static void handleFileUploads(Page page, Map<String, String> formValues) throws Exception {
		Locator fileInputs = page.locator(
				"form[class='container page-form activeform'] section:not(.hide) div.form-group div:not(.hide) input[type='file']:not([id='input-image'])");
		List<String> filePaths = Arrays.asList(
				"C:\\Users\\Anbarasan\\eclipse-workspace\\Patient_Intake_Process\\InsuranceFiles\\Photgraph.jpg",
				"C:\\Users\\Anbarasan\\eclipse-workspace\\Patient_Intake_Process\\InsuranceFiles\\Photgraph.jpg");

		for (int i = 0; i < Math.min(fileInputs.count(), filePaths.size()); i++) {
			Locator fileInput = fileInputs.nth(i);
			String filePath = filePaths.get(i);
			fileInput.setInputFiles(Paths.get(filePath));
			formValues.put("File Upload " + (i + 1), Paths.get(filePath).getFileName().toString());

			Locator modalSaveBtn = page
					.locator("div.modal.fade.show div div div div.common-action-btn.col-3.text-center.save-modal");
			modalSaveBtn.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE).setTimeout(7000));
			modalSaveBtn.click();
			page.waitForTimeout(3000);
		}
	}

	@SuppressWarnings({ "deprecation", })
	static void handleTextInputs(Page page, Map<String, String> formValues) throws Exception {
		Locator locator = page.locator("section:not(.hide) div:not(.hide) div:not(.hide)  input[data-labelname]");
		for (int i = 0; i < locator.count(); i++) {
			Locator inputField = locator.nth(i);
			String label = inputField.getAttribute("data-labelname");
			if (label != null && !label.isEmpty()) {
				Locator field = inputField.first();
				String type = field.getAttribute("type");
				String placeholder = field.getAttribute("placeholder");
				String valueToFill = null;
				boolean isEmpty = field.inputValue().trim().isEmpty();

				switch (type.toLowerCase()) {
				case "email":
					valueToFill = "test@example.com";
					break;
				case "text":
					if (label.contains("City"))
						valueToFill = "Schenectady";
					else if (label.contains("State"))
						valueToFill = "NY";
					else if (isEmpty)
						valueToFill = label;
					break;
				case "tel":
					if (label.contains("Expiration")) {
						field.type("10/10/2029");
						Thread.sleep(500);
						
					} else if ("MM/DD/YYYY".equals(placeholder) && isEmpty) {
						field.type("10/10/1990");
						page.keyboard().press("Escape");
						Thread.sleep(500);
						page.waitForTimeout(500);
					} else if (label.equalsIgnoreCase("SSN") || label.equals("Social Security Number")) {
						field.type("123456789");
					} else if (label.equalsIgnoreCase("Zip Code")) {
						valueToFill = "10001";
					} else if (label.toLowerCase().contains("phone") || label.contains("Number")) {
						valueToFill = "9172384712";
					} else if (isEmpty) {
						valueToFill = "01";
					}
					break;
				}
				if (valueToFill != null && isEmpty) {
					field.fill(valueToFill);
				}
				formValues.put(label, field.inputValue().trim());
			}
		}
	}

	static void handleSubmit(Page page, String pagename) {
		Locator continueBtn = page.locator("form.activeform button.submit_form")
				.filter(new Locator.FilterOptions().setHasText("Continue"));
		if (continueBtn.count() > 0) {
			try {
				Response response = page.waitForResponse(
						res -> res.url().contains("apifunction.php") && res.status() == 200,
						() -> continueBtn.first().click());

				if (response.status() != 200) {
					System.out.println("Status Code: " + response.status());
					System.out.println("Response Body: " + response.text());
					page.waitForTimeout(2000);
					intake_pageLoading.pageLoader(page);

				}

			} catch (Exception e) {
				System.out.println(pagename + " Submit throws an Exception : " + e);
			}
		}
	}

}
