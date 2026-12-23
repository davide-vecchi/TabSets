package com.davidevecchi.tabsets;

import java.util.ArrayList;
import java.util.List;

/**
 * A named tab set: the ordered stored paths of the files and the stored path of the selected file.
 */
public final class TabSet {

	/**
	 * Display name of the tab set as first entered by the user.
	 */
	public String name = "";
	
	/**
	 * Ordered stored paths of the files in the tab set; paths inside the project are relative to the project base dir.
	 */
	public List<String> filePaths = new ArrayList<>();
	
	/**
	 * Stored path of the selected file, or {@code null} when no file was selected.
	 */
	public String selectedFilePath = null;
	
}
