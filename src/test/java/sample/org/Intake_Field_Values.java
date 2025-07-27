package sample.org;


import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.WaitForSelectorState;

public class Intake_Field_Values {
	
	public static void Textfield(Page page, String values, String ans) {
	    Locator input = page.locator("(//input[@data-labelname='" + values + "'])[1]");
	    input.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

	    String currentValue = input.inputValue();
	    if (currentValue == null || currentValue.trim().isEmpty()) {
	        input.fill(ans);
	    } else {
	        System.out.println("Field '" + values + "' already has a value: '" + currentValue + "'. Skipping fill.");
	    }
	}
}
