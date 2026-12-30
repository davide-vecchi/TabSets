package com.davidevecchi.tabsets.ui;

import com.davidevecchi.tabsets.TabSet;
import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetTabTooltipProvider;
import com.davidevecchi.tabsets.TabSetsDraft;
import com.davidevecchi.tabsets.TabSetsSettings;
import com.davidevecchi.tabsets.TabSetsSettings.MembershipDisplay;
import com.davidevecchi.tabsets.TabSetsState;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionToolbar;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.actionSystem.ShortcutSet;
import com.intellij.openapi.options.Configurable;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.AnActionButton;
import com.intellij.ui.CommonActionsPanel;
import org.jetbrains.annotations.NotNull;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.DropMode;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.TransferHandler;
import javax.swing.TransferHandler.TransferSupport;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.StringTokenizer;
import java.util.function.BooleanSupplier;


/**
 * Project-level Settings page (Settings > Tools > TabSets) hosting the Sets management master-detail UI and the
 * application-wide membership display and opening mode settings; edits are held in a working copy and committed only
 * on Apply/OK.
 */
public final class TabSetsConfigurable implements Configurable {

	/**
	 * Vertical orientation value accepted by {@link ActionToolbar#setOrientation(int)}.
	 */
	private static final int TOOLBAR_ORIENTATION_VERTICAL = 1;
	
	/**
	 * The project whose tab sets are managed.
	 */
	private final Project project;
	
	/**
	 * Editable working copy of the project tab sets and last-used name, committed only on Apply/OK.
	 */
	private TabSetsDraft draft;
	
	/**
	 * Root panel of the Settings page, {@code null} until {@link #createComponent()} builds it.
	 */
	private JPanel rootPanel;
	
	/**
	 * List model of the project tab sets shown on the left.
	 */
	private DefaultListModel<TabSet> setsModel;
	
	/**
	 * List of the project tab sets shown on the left.
	 */
	private JList<TabSet> setsList;
	
	/**
	 * Button applying the name field to the selected tab set.
	 */
	private JButton renameSetButton;
	
	/**
	 * Button deleting the selected tab set from the working copy.
	 */
	private JButton deleteSetButton;
	
	/**
	 * Text field holding the name of the selected tab set for renaming.
	 */
	private JTextField nameField;
	
	/**
	 * List model of the stored paths of the selected tab set, in tab order.
	 */
	private DefaultListModel<String> tabsModel;
	
	/**
	 * Reorderable list of the stored paths of the selected tab set.
	 */
	private JList<String> tabsList;
	
	/**
	 * Vertical toolbar beside the tabs list holding the Move Up, Move Down and Remove actions.
	 */
	private ActionToolbar tabsToolbar;
	
	/**
	 * Button marking the single selected tab as the file active on open.
	 */
	private JButton setSelectedOnOpenButton;
	
	/**
	 * Button clearing the file active on open of the selected tab set.
	 */
	private JButton clearSelectedOnOpenButton;
	
	/**
	 * Button removing all missing files from the selected tab set after confirmation.
	 */
	private JButton removeMissingFilesButton;
	
	/**
	 * Radio selecting tooltip-only membership display.
	 */
	private JRadioButton tooltipOnlyRadio;
	
	/**
	 * Radio selecting caption-only membership display.
	 */
	private JRadioButton captionOnlyRadio;
	
	/**
	 * Radio selecting both tooltip and caption membership display.
	 */
	private JRadioButton bothRadio;
	
	/**
	 * Text field holding the caption format.
	 */
	private JTextField captionFormatField;
	
	/**
	 * Label showing the caption format preview.
	 */
	private JLabel captionPreviewLabel;
	
	/**
	 * Radio selecting the replacing open mode.
	 */
	private JRadioButton replaceModeRadio;
	
	/**
	 * Radio selecting the additive open mode.
	 */
	private JRadioButton additiveModeRadio;
	
	/**
	 * Guard preventing list selection listeners from reacting while the models are rebuilt.
	 */
	private boolean refreshing;
	
	/**
	 * Creates the project-level Settings page.
	 *
	 * @param project {@link #project}.
	 */
	public TabSetsConfigurable(Project project) {
	
		super();
		
		this.project = project;
	}
	
	/**
	 * Returns the display name of the Settings page.
	 *
	 * @return the display name {@code TabSets}.
	 */
	@Override
	public String getDisplayName() {
	
		final String result = "TabSets";
		
		return result;
	}
	
	/**
	 * Builds the Settings page component once and loads the current tab sets and settings into the working copy.
	 *
	 * @return the root component of the Settings page.
	 */
	@Override
	public JComponent createComponent() {
	
		if (this.rootPanel == null) {
		
			buildUi();
			
			reset();
		}
		final JComponent result = this.rootPanel;
		
		return result;
	}
	
	/**
	 * Returns whether the working copy differs from the live project tab sets or application settings.
	 *
	 * @return {@code true} when there are pending changes to apply.
	 */
	@Override
	public boolean isModified() {
	
		final boolean result;
		
		if (this.draft == null || this.rootPanel == null) {
		
			result = false;
		}
		else {
		
			final TabSetsState state = TabSetsState.getInstance(this.project);
			
			final TabSetsSettings settings = TabSetsSettings.getInstance();
			
			final boolean setsModified = this.draft.isModified(state.getTabSets(), state.getLastUsedTabSetName());
			
			final boolean displayModified = getSelectedMembershipDisplay() != settings.getMembershipDisplay();
			
			final boolean formatModified = ! TabSetsSettings.normalizeCaptionFormat(this.captionFormatField.getText()).equals(settings.getCaptionFormat());
			
			final boolean openModeModified = isReplaceModeSelected() != settings.isCloseEditorsOnLoad();
			
			result = setsModified || displayModified || formatModified || openModeModified;
		}
		return result;
	}
	
	/**
	 * Commits the working copy to the project tab set state and the application settings, then refreshes the open tab
	 * captions and tooltips.
	 */
	@Override
	public void apply() {
	
		if (this.draft != null) {
		
			final TabSetsState state = TabSetsState.getInstance(this.project);
			
			final TabSetsSettings settings = TabSetsSettings.getInstance();
			
			state.applyTabSets(this.draft.getTabSets(), this.draft.getLastUsedTabSetName());
			
			settings.setMembershipDisplay(getSelectedMembershipDisplay());
			
			settings.setCaptionFormat(this.captionFormatField.getText());
			
			settings.setCloseEditorsOnLoad(isReplaceModeSelected());
			
			final TabSet selectedSet = getSelectedTabSet();
			
			settings.setLastSettingsSelectedTabSetName(selectedSet == null ? null : selectedSet.name);
			
			this.captionFormatField.setText(settings.getCaptionFormat());
			
			TabSetService.refreshTabTooltips(this.project);
		}
	}
	
	/**
	 * Reloads the working copy and the UI controls from the live project tab sets and application settings, discarding
	 * unapplied changes.
	 */
	@Override
	public void reset() {
	
		if (this.rootPanel == null) {
		
			createComponent();
		}
		if (this.rootPanel != null) {
		
			final TabSetsState state = TabSetsState.getInstance(this.project);
			
			final TabSetsSettings settings = TabSetsSettings.getInstance();
			
			this.draft = TabSetsDraft.copyOf(state.getTabSets(), state.getLastUsedTabSetName());
			
			this.refreshing = true;
			
			selectMembershipDisplay(settings.getMembershipDisplay());
			
			this.captionFormatField.setText(settings.getCaptionFormat());
			
			if (settings.isCloseEditorsOnLoad()) {
			
				this.replaceModeRadio.setSelected(true);
			}
			else {
			
				this.additiveModeRadio.setSelected(true);
			}
			this.refreshing = false;
			
			final TabSet rememberedSet = findTabSetByName(this.draft.getTabSets(), settings.getLastSettingsSelectedTabSetName());
			
			refreshSetsModel(rememberedSet);
			
			onMembershipDisplayChanged();
		}
	}
	
	/**
	 * Returns the preferred focused component of the page.
	 *
	 * @return the tab set list.
	 */
	@Override
	public JComponent getPreferredFocusedComponent() {
	
		final JComponent result = this.setsList;
		
		return result;
	}
	
	/**
	 * Builds the master-detail Sets management UI and the application settings sections.
	 */
	private void buildUi() {
	
		this.setsModel = new DefaultListModel<>();
		
		this.setsList = new JList<>(this.setsModel);
		
		this.setsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		
		this.setsList.setCellRenderer(new DefaultListCellRenderer() {
		
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
			
				final Component component = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
				
				if (component instanceof JLabel && value instanceof TabSet) {
				
					final TabSet tabSet = (TabSet) value;
					
					final int count = tabSet.filePaths == null ? 0 : tabSet.filePaths.size();
					
					((JLabel) component).setText(tabSet.name + " (" + TabSetService.tabCountText(count) + ")");
				}
				return component;
			}
		});
		
		this.setsList.addListSelectionListener(event -> {
		
			if (! event.getValueIsAdjusting() && ! this.refreshing) {
			
				onSetSelectionChanged();
			}
		});
		
		this.setsList.addMouseListener(new MouseAdapter() {
		
			@Override
			public void mouseClicked(MouseEvent event) {
			
				if (event.getClickCount() == 2) {
				
					focusNameField();
				}
			}
		});
		
		this.setsList.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke("F2"), "TabSets.Rename");
		
		this.setsList.getActionMap().put("TabSets.Rename", new AbstractAction() {
		
			@Override
			public void actionPerformed(ActionEvent event) {
			
				focusNameField();
			}
		});
		
		this.renameSetButton = new JButton("Rename");
		
		this.renameSetButton.addActionListener(event -> applyRename());
		
		this.deleteSetButton = new JButton("Delete");
		
		this.deleteSetButton.addActionListener(event -> deleteSelectedSet());
		
		final JPanel leftButtons = new JPanel(new GridLayout(1, 2, 8, 0));
		
		leftButtons.add(this.renameSetButton);
		
		leftButtons.add(this.deleteSetButton);
		
		final JPanel leftPanel = new JPanel(new BorderLayout(0, 8));
		
		leftPanel.setBorder(createSectionBorder("Tab sets"));
		
		leftPanel.add(new JScrollPane(this.setsList), BorderLayout.CENTER);
		
		leftPanel.add(leftButtons, BorderLayout.SOUTH);
		
		this.nameField = new JTextField();
		
		this.nameField.addActionListener(event -> applyRename());
		
		this.tabsModel = new DefaultListModel<>();
		
		this.tabsList = new JList<String>(this.tabsModel) {
		
			@Override
			public String getToolTipText(MouseEvent event) {
			
				final int index = locationToIndex(event.getPoint());
				
				final Rectangle bounds = index < 0 ? null : getCellBounds(index, index);
				
				final String result;
				
				if (index < 0 || bounds == null || ! bounds.contains(event.getPoint())) {
				
					result = null;
				}
				else {
				
					final String path = tabsModel.getElementAt(index);
					
					final TabSet selectedSet = getSelectedTabSet();
					
					final List<String> otherSets = selectedSet == null || draft == null ? new ArrayList<>() : draft.getOtherContainingSetNames(path, selectedSet);
					
					final StringBuilder builder = new StringBuilder(path);
					
					if (isMissingPath(path)) {
					
						builder.append(" (file no longer exists)");
					}
					if (! otherSets.isEmpty()) {
					
						builder.append(" (also in: ").append(String.join(", ", otherSets)).append(")");
					}
					result = builder.toString();
				}
				return result;
			}
		};
		
		this.tabsList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
		
		this.tabsList.setVisibleRowCount(8);
		
		this.tabsList.addListSelectionListener(event -> {
		
			if (! event.getValueIsAdjusting() && ! this.refreshing) {
			
				updateButtonStates();
			}
		});
		
		this.tabsList.setCellRenderer(new DefaultListCellRenderer() {
		
			@Override
			public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
			
				final Component component = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
				
				if (component instanceof JLabel && value instanceof String) {
				
					final String path = (String) value;
					
					final TabSet selectedSet = getSelectedTabSet();
					
					final boolean selectedOnOpen = selectedSet != null && selectedSet.selectedFilePath != null && selectedSet.selectedFilePath.equalsIgnoreCase(path);
					
					final List<String> otherSets = selectedSet == null || draft == null ? new ArrayList<>() : draft.getOtherContainingSetNames(path, selectedSet);
					
					final StringBuilder builder = new StringBuilder("<html>");
					
					if (selectedOnOpen) {
					
						builder.append("\u2605 ");
					}
					if (isMissingPath(path)) {
					
						builder.append("<font color=\"red\">(missing)</font> ");
					}
					builder.append(escapeHtml(TabSetService.tabName(path)));
					
					if (! otherSets.isEmpty()) {
					
						builder.append(" <font color=\"gray\">(also in: ").append(escapeHtml(String.join(", ", otherSets))).append(")</font>");
					}
					builder.append("<br><font color=\"gray\">&nbsp;&nbsp;&nbsp;&nbsp;").append(escapeHtml(path)).append("</font></html>");
					
					((JLabel) component).setText(builder.toString());
				}
				return component;
			}
		});
		
		configureDragAndDrop();
		
		final JComponent tabsToolbarComponent = createTabsToolbar();
		
		this.setSelectedOnOpenButton = new JButton("Set as Active on Open");
		
		this.setSelectedOnOpenButton.addActionListener(event -> setSelectedTabOnOpen());
		
		this.clearSelectedOnOpenButton = new JButton("Clear \"Set as Active on Open\"");
		
		this.clearSelectedOnOpenButton.addActionListener(event -> clearSelectedTabOnOpen());
		
		this.removeMissingFilesButton = new JButton("Remove Missing Files from Set...");
		
		this.removeMissingFilesButton.addActionListener(event -> confirmRemoveMissingFiles());
		
		final JPanel tabButtons = new JPanel(new GridLayout(0, 3, 8, 8));
		
		tabButtons.add(this.setSelectedOnOpenButton);
		
		tabButtons.add(this.clearSelectedOnOpenButton);
		
		tabButtons.add(this.removeMissingFilesButton);
		
		final JPanel tabsArea = new JPanel(new BorderLayout(4, 0));
		
		tabsArea.add(tabsToolbarComponent, BorderLayout.WEST);
		
		tabsArea.add(new JScrollPane(this.tabsList), BorderLayout.CENTER);
		
		final JPanel namePanel = new JPanel(new BorderLayout(8, 0));
		
		namePanel.add(new JLabel("Name:"), BorderLayout.WEST);
		
		namePanel.add(this.nameField, BorderLayout.CENTER);
		
		final JPanel detailsPanel = new JPanel(new BorderLayout(0, 8));
		
		detailsPanel.setBorder(createSectionBorder("Selected tab set"));
		
		detailsPanel.add(namePanel, BorderLayout.NORTH);
		
		detailsPanel.add(tabsArea, BorderLayout.CENTER);
		
		detailsPanel.add(tabButtons, BorderLayout.SOUTH);
		
		final JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, detailsPanel);
		
		splitPane.setResizeWeight(0.3);
		
		splitPane.setDividerLocation(240);
		
		final JPanel membershipPanel = new JPanel(new GridLayout(0, 1, 4, 4));
		
		membershipPanel.setBorder(createSectionBorder("Membership display"));
		
		this.tooltipOnlyRadio = new JRadioButton("Tooltip only");
		
		this.captionOnlyRadio = new JRadioButton("Tab caption only");
		
		this.bothRadio = new JRadioButton("Both");
		
		final ButtonGroup membershipGroup = new ButtonGroup();
		
		membershipGroup.add(this.tooltipOnlyRadio);
		
		membershipGroup.add(this.captionOnlyRadio);
		
		membershipGroup.add(this.bothRadio);
		
		this.tooltipOnlyRadio.addActionListener(event -> onMembershipDisplayChanged());
		
		this.captionOnlyRadio.addActionListener(event -> onMembershipDisplayChanged());
		
		this.bothRadio.addActionListener(event -> onMembershipDisplayChanged());
		
		final JPanel membershipRadios = new JPanel(new GridLayout(1, 3, 8, 0));
		
		membershipRadios.add(this.tooltipOnlyRadio);
		
		membershipRadios.add(this.captionOnlyRadio);
		
		membershipRadios.add(this.bothRadio);
		
		this.captionFormatField = new JTextField();
		
		this.captionFormatField.getDocument().addDocumentListener(new DocumentListener() {
		
			@Override
			public void insertUpdate(DocumentEvent event) {
			
				updateCaptionPreview();
			}
			
			@Override
			public void removeUpdate(DocumentEvent event) {
			
				updateCaptionPreview();
			}
			
			@Override
			public void changedUpdate(DocumentEvent event) {
			
				updateCaptionPreview();
			}
		});
		
		final JPanel formatPanel = new JPanel(new BorderLayout(8, 0));
		
		formatPanel.add(new JLabel("Caption format:"), BorderLayout.WEST);
		
		formatPanel.add(this.captionFormatField, BorderLayout.CENTER);
		
		final JLabel hintLabel = new JLabel("Placeholders: {name} = default tab title, {sets} = containing set names");
		
		this.captionPreviewLabel = new JLabel();
		
		membershipPanel.add(membershipRadios);
		
		membershipPanel.add(formatPanel);
		
		membershipPanel.add(hintLabel);
		
		membershipPanel.add(this.captionPreviewLabel);
		
		final JPanel openingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
		
		openingPanel.setBorder(createSectionBorder("Opening a set - Default mode"));
		
		this.replaceModeRadio = new JRadioButton("Replace open tabs first (replacing mode)");
		
		this.additiveModeRadio = new JRadioButton("Add to already open tabs (additive mode)");
		
		final ButtonGroup openModeGroup = new ButtonGroup();
		
		openModeGroup.add(this.replaceModeRadio);
		
		openModeGroup.add(this.additiveModeRadio);
		
		openingPanel.add(this.replaceModeRadio);
		
		openingPanel.add(this.additiveModeRadio);
		
		final JPanel openingRow = new JPanel(new BorderLayout());
		
		final JPanel openingHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		
		openingHolder.add(openingPanel);
		
		openingRow.add(openingHolder, BorderLayout.NORTH);
		
		final JPanel settingsPanel = new JPanel(new GridLayout(1, 2, 8, 0));
		
		settingsPanel.add(membershipPanel);
		
		settingsPanel.add(openingRow);
		
		this.rootPanel = new JPanel(new BorderLayout(0, 12));
		
		this.rootPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
		
		this.rootPanel.add(splitPane, BorderLayout.CENTER);
		
		this.rootPanel.add(settingsPanel, BorderLayout.SOUTH);
	}
	
	/**
	 * Creates the vertical toolbar beside the tabs list with the standard Move Up, Move Down and Remove actions,
	 * using the same icons, tooltip names and keyboard shortcuts as Project Structure's toolbar buttons.
	 *
	 * @return the toolbar component aligned at the top of its holder.
	 */
	private JComponent createTabsToolbar() {
	
		final DefaultActionGroup group = new DefaultActionGroup();
		
		group.add(createTabsToolbarAction("Move Up", "Move the selected tabs up", CommonActionsPanel.Buttons.UP, () -> moveSelectedTabs(true), this::canMoveSelectedTabsUp));
		
		group.add(createTabsToolbarAction("Move Down", "Move the selected tabs down", CommonActionsPanel.Buttons.DOWN, () -> moveSelectedTabs(false), this::canMoveSelectedTabsDown));
		
		group.add(createTabsToolbarAction("Remove", "Remove the selected tabs from the tab set", CommonActionsPanel.Buttons.REMOVE, this::removeSelectedTabs, this::canActOnSelectedTabs));
		
		final ActionToolbar toolbar = ActionManager.getInstance().createActionToolbar("TabSets.SettingsTabActions", group, true);
		
		toolbar.setOrientation(TOOLBAR_ORIENTATION_VERTICAL);
		
		toolbar.setTargetComponent(this.tabsList);
		
		this.tabsToolbar = toolbar;
		
		final JPanel holder = new JPanel(new BorderLayout());
		
		holder.add(toolbar.getComponent(), BorderLayout.NORTH);
		
		final JComponent result = holder;
		
		return result;
	}
	
	/**
	 * Creates one icon-only toolbar action with the platform standard icon and shortcut of the given common action
	 * button, enabled when tabs are selected and bound to the tabs list for keyboard activation.
	 *
	 * @param text the action text shown in the tooltip.<br>
	 *
	 * @param description the action description.<br>
	 *
	 * @param button the common action button providing the icon and shortcut.<br>
	 *
	 * @param action the action run when the button or shortcut is activated.<br>
	 *
	 * @param enabled the predicate deciding whether the action is enabled.
	 *
	 * @return the configured toolbar action.
	 */
	private AnActionButton createTabsToolbarAction(String text, String description, CommonActionsPanel.Buttons button, Runnable action, BooleanSupplier enabled) {
	
		final ShortcutSet shortcuts = CommonActionsPanel.getCommonShortcut(button);
		
		final AnActionButton result = new AnActionButton(text, description, button.getIcon()) {
		
			/**
			 * Runs the action when the button or its shortcut is activated.
			 *
			 * @param event the action event.
			 */
			@Override
			public void actionPerformed(@NotNull AnActionEvent event) {
			
				action.run();
			}
			
			/**
			 * Returns the EDT as the action update thread because the enabled state reads the Swing list selection.
			 *
			 * @return {@link ActionUpdateThread#EDT}.
			 */
			@Override
			public @NotNull ActionUpdateThread getActionUpdateThread() {
			
				final ActionUpdateThread updateThread = ActionUpdateThread.EDT;
				
				return updateThread;
			}
		};
		
		result.addCustomUpdater(event -> enabled.getAsBoolean());
		
		result.setShortcut(shortcuts);
		
		result.registerCustomShortcutSet(shortcuts, this.tabsList);
		
		return result;
	}
	
	/**
	 * Returns whether tabs of the selected tab set are selected and an action can act on them.
	 *
	 * @return {@code true} when at least one tab is selected in the tabs list.
	 */
	private boolean canActOnSelectedTabs() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		final boolean result = selectedSet != null && this.draft != null && this.tabsList != null && this.tabsList.getSelectedIndices().length > 0;
		
		return result;
	}
	
	/**
	 * Returns whether the Move Up action can move the selected tabs, disabled when the topmost tab is selected.
	 *
	 * @return {@code true} when tabs are selected and the topmost tab is not among them.
	 */
	private boolean canMoveSelectedTabsUp() {
	
		final boolean result = canActOnSelectedTabs() && this.tabsList.getSelectedIndices()[0] > 0;
		
		return result;
	}
	
	/**
	 * Returns whether the Move Down action can move the selected tabs, disabled when the bottommost tab is selected.
	 *
	 * @return {@code true} when tabs are selected and the bottommost tab is not among them.
	 */
	private boolean canMoveSelectedTabsDown() {
	
		boolean enabled = false;
		
		if (canActOnSelectedTabs()) {
		
			final int[] selectedIndices = this.tabsList.getSelectedIndices();
			
			final int lastSelectedIndex = selectedIndices[selectedIndices.length - 1];
			
			enabled = lastSelectedIndex < this.tabsList.getModel().getSize() - 1;
		}
		final boolean result = enabled;
		
		return result;
	}
	
	/**
	 * Enables drag-and-drop reordering of the tabs list, moving the dragged selected tabs to the drop index.
	 */
	private void configureDragAndDrop() {
	
		if (! GraphicsEnvironment.isHeadless()) {
		
			this.tabsList.setDragEnabled(true);
			
			this.tabsList.setDropMode(DropMode.INSERT);
			
			this.tabsList.setTransferHandler(new TransferHandler() {
			
				@Override
				public int getSourceActions(JComponent component) {
				
					final int result = TransferHandler.MOVE;
					
					return result;
				}
				
				@Override
				protected Transferable createTransferable(JComponent component) {
				
					final int[] indices = tabsList.getSelectedIndices();
					
					final StringBuilder builder = new StringBuilder();
					
					for (int index = 0; index < indices.length; index++) {
					
						if (index > 0) {
						
							builder.append(',');
						}
						builder.append(indices[index]);
					}
					final Transferable result = new StringSelection(builder.toString());
					
					return result;
				}
				
				@Override
				public boolean canImport(TransferSupport support) {
				
					final boolean result = support.isDrop() && support.isDataFlavorSupported(DataFlavor.stringFlavor);
					
					return result;
				}
				
				@Override
				public boolean importData(TransferSupport support) {
				
					final boolean result = importTabs(support);
					
					return result;
				}
			});
		}
	}
	
	/**
	 * Imports dragged tabs into the tabs list by moving the dragged selected paths before the drop index.
	 *
	 * @param support the drop transfer support.
	 *
	 * @return {@code true} when the tabs were moved.
	 */
	private boolean importTabs(TransferSupport support) {
	
		boolean moved = false;
		
		if (support.isDrop() && support.isDataFlavorSupported(DataFlavor.stringFlavor)) {
		
			try {
			
				final String data = (String) support.getTransferable().getTransferData(DataFlavor.stringFlavor);
				
				final JList.DropLocation dropLocation = (JList.DropLocation) support.getDropLocation();
				
				final int dropIndex = dropLocation.getIndex();
				
				final int[] sourceIndices = parseIndices(data);
				
				final TabSet selectedSet = getSelectedTabSet();
				
				final List<String> selectedPaths = new ArrayList<>();
				
				if (selectedSet != null && selectedSet.filePaths != null) {
				
					for (int sourceIndex : sourceIndices) {
					
						if (sourceIndex >= 0 && sourceIndex < selectedSet.filePaths.size()) {
						
							selectedPaths.add(selectedSet.filePaths.get(sourceIndex));
						}
					}
				}
				moved = this.draft != null && this.draft.moveFilePathsTo(selectedSet, selectedPaths, dropIndex);
				
				if (moved) {
				
					refreshTabsModel(selectedPaths);
				}
			}
			catch (UnsupportedFlavorException | IOException exception) {
			
				moved = false;
			}
		}
		final boolean result = moved;
		
		return result;
	}
	
	/**
	 * Parses the comma-separated list indices produced by the drag-and-drop transferable.
	 *
	 * @param data the comma-separated indices.
	 *
	 * @return the parsed indices, empty when the data is blank or invalid.
	 */
	private static int[] parseIndices(String data) {
	
		final List<Integer> indices = new ArrayList<>();
		
		if (data != null && ! data.isEmpty()) {
		
			final StringTokenizer tokenizer = new StringTokenizer(data, ",");
			
			while (tokenizer.hasMoreTokens()) {
			
				final String token = tokenizer.nextToken();
				
				try {
				
					indices.add(Integer.valueOf(Integer.parseInt(token.trim())));
				}
				catch (NumberFormatException exception) {
				
					// Ignore malformed indices, keeping the valid ones.
				}
			}
		}
		final int[] result = new int[indices.size()];
		
		for (int index = 0; index < indices.size(); index++) {
		
			result[index] = indices.get(index).intValue();
		}
		return result;
	}
	
	/**
	 * Returns the tab set currently selected in the left list.
	 *
	 * @return the selected tab set, or {@code null} when none is selected.
	 */
	private TabSet getSelectedTabSet() {
	
		final TabSet result = this.setsList == null ? null : this.setsList.getSelectedValue();
		
		return result;
	}
	
	/**
	 * Updates the details panel when the selected tab set changes in the left list.
	 */
	private void onSetSelectionChanged() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		this.nameField.setText(selectedSet == null ? "" : selectedSet.name);
		
		this.nameField.setEnabled(selectedSet != null);
		
		refreshTabsModel(null);
	}
	
	/**
	 * Returns the tab set with the given display name, matching trimmed and case-insensitively.
	 *
	 * @param tabSets the tab sets to search.<br>
	 *
	 * @param name the display name to find, may be {@code null}.
	 *
	 * @return the matching tab set, or {@code null} when none matches.
	 */
	private static TabSet findTabSetByName(List<TabSet> tabSets, String name) {
	
		final String normalized = TabSetsState.normalizeName(name);
		
		final TabSet result;
		
		if (normalized == null) {
		
			result = null;
		}
		else {
		
			TabSet found = null;
			
			for (TabSet tabSet : tabSets) {
			
				if (tabSet != null && normalized.equals(TabSetsState.normalizeName(tabSet.name))) {
				
					found = tabSet;
					
					break;
				}
			}
			result = found;
		}
		return result;
	}
	
	/**
	 * Rebuilds the left tab set list from the working copy and selects the given set or the first one when none is
	 * given.
	 *
	 * @param selected the tab set to select, may be {@code null}.
	 */
	private void refreshSetsModel(TabSet selected) {
	
		final TabSet previous = selected == null ? null : selected;
		
		this.refreshing = true;
		
		this.setsModel.clear();
		
		if (this.draft != null) {
		
			for (TabSet tabSet : this.draft.getTabSets()) {
			
				this.setsModel.addElement(tabSet);
			}
		}
		final int index;
		
		if (previous != null && this.setsModel.contains(previous)) {
		
			index = this.setsModel.indexOf(previous);
		}
		else if (! this.setsModel.isEmpty()) {
		
			index = 0;
		}
		else {
		
			index = -1;
		}
		if (index >= 0) {
		
			this.setsList.setSelectedIndex(index);
		}
		else {
		
			this.setsList.clearSelection();
		}
		this.refreshing = false;
		
		onSetSelectionChanged();
		
		updateButtonStates();
	}
	
	/**
	 * Rebuilds the tabs list from the selected tab set and optionally reselects the given stored paths.
	 *
	 * @param selectedPaths the stored paths to select after rebuilding, may be {@code null}.
	 */
	private void refreshTabsModel(List<String> selectedPaths) {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		this.refreshing = true;
		
		this.tabsModel.clear();
		
		if (selectedSet != null && selectedSet.filePaths != null) {
		
			for (String path : selectedSet.filePaths) {
			
				this.tabsModel.addElement(path);
			}
		}
		this.tabsList.clearSelection();
		
		if (selectedPaths != null) {
		
			final List<Integer> selectedIndices = new ArrayList<>();
			
			for (int index = 0; index < this.tabsModel.size(); index++) {
			
				final String path = this.tabsModel.getElementAt(index);
				
				if (containsPathIgnoreCase(selectedPaths, path)) {
				
					selectedIndices.add(Integer.valueOf(index));
				}
			}
			final int[] indices = new int[selectedIndices.size()];
			
			for (int index = 0; index < selectedIndices.size(); index++) {
			
				indices[index] = selectedIndices.get(index).intValue();
			}
			this.tabsList.setSelectedIndices(indices);
		}
		this.refreshing = false;
		
		this.tabsList.repaint();
		
		this.setsList.repaint();
		
		updateButtonStates();
	}
	
	/**
	 * Returns the stored paths of the tabs currently selected in the tabs list.
	 *
	 * @return the selected stored paths in list order, empty when none is selected.
	 */
	private List<String> getSelectedTabPaths() {
	
		final List<String> result = new ArrayList<>();
		
		final TabSet selectedSet = getSelectedTabSet();
		
		if (selectedSet != null && selectedSet.filePaths != null) {
		
			final int[] selectedIndices = this.tabsList.getSelectedIndices();
			
			for (int selectedIndex : selectedIndices) {
			
				if (selectedIndex >= 0 && selectedIndex < selectedSet.filePaths.size()) {
				
					result.add(selectedSet.filePaths.get(selectedIndex));
				}
			}
		}
		return result;
	}
	
	/**
	 * Applies the name field text to the selected tab set after validation, showing an error dialog when the name is
	 * blank or matches another tab set.
	 */
	private void applyRename() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		if (selectedSet != null && this.draft != null) {
		
			final String error = this.draft.validateRename(selectedSet, this.nameField.getText());
			
			if (error != null) {
			
				Messages.showErrorDialog(this.project, error, "Rename Tab Set");
			}
			else {
			
				this.draft.renameTabSet(selectedSet, this.nameField.getText());
				
				this.nameField.setText(selectedSet.name);
				
				this.setsList.repaint();
				
				this.tabsList.repaint();
				
				updateButtonStates();
			}
		}
	}
	
	/**
	 * Moves keyboard focus to the name field and selects its text for renaming the selected tab set.
	 */
	private void focusNameField() {
	
		if (this.nameField != null && this.nameField.isEnabled()) {
		
			this.nameField.requestFocusInWindow();
			
			this.nameField.selectAll();
		}
	}
	
	/**
	 * Deletes the selected tab set from the working copy and selects the neighbouring set in the left list.
	 */
	private void deleteSelectedSet() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		if (selectedSet != null && this.draft != null) {
		
			final int oldIndex = this.setsList.getSelectedIndex();
			
			final int size = this.setsModel.size();
			
			TabSet nextSelection = null;
			
			if (oldIndex + 1 < size) {
			
				nextSelection = this.setsModel.getElementAt(oldIndex + 1);
			}
			else if (oldIndex - 1 >= 0) {
			
				nextSelection = this.setsModel.getElementAt(oldIndex - 1);
			}
			this.draft.deleteTabSet(selectedSet);
			
			refreshSetsModel(nextSelection);
		}
	}
	
	/**
	 * Moves the selected tabs of the selected tab set up or down as a block and keeps them selected.
	 *
	 * @param moveUp {@code true} to move up, {@code false} to move down.
	 */
	private void moveSelectedTabs(boolean moveUp) {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		final List<String> selectedPaths = getSelectedTabPaths();
		
		if (selectedSet != null && this.draft != null && this.draft.moveFilePaths(selectedSet, selectedPaths, moveUp)) {
		
			refreshTabsModel(selectedPaths);
		}
	}
	
	/**
	 * Removes the selected tabs from the selected tab set in the working copy and selects the tab that followed the
	 * last removed one, or the tab before the first removed one when none followed it.
	 */
	private void removeSelectedTabs() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		final List<String> selectedPaths = getSelectedTabPaths();
		
		if (selectedSet != null && this.draft != null && ! selectedPaths.isEmpty()) {
		
			final String pathToSelect = getPathToSelectAfterRemoval(selectedSet, this.tabsList.getSelectedIndices(), selectedPaths);
			
			this.draft.removeFilePaths(selectedSet, selectedPaths);
			
			refreshTabsModel(pathToSelect == null ? null : Collections.singletonList(pathToSelect));
		}
	}
	
	/**
	 * Asks for confirmation and removes all missing files from the selected tab set in the working copy.
	 */
	private void confirmRemoveMissingFiles() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		if (selectedSet != null && this.draft != null) {
		
			final List<String> missingPaths = getMissingPaths(selectedSet);
			
			if (! missingPaths.isEmpty() && RemoveMissingFilesDialog.confirm(this.project, selectedSet.name, missingPaths)) {
			
				removeMissingFiles(selectedSet, missingPaths);
			}
		}
	}
	
	/**
	 * Removes the given missing stored paths from the tab set in the working copy and refreshes the Selected tab set
	 * section, selecting the tab that followed the last removed one or the tab before the first removed one when none
	 * followed it.
	 *
	 * @param selectedSet the tab set to clean.<br>
	 *
	 * @param missingPaths the missing stored paths to remove.
	 */
	private void removeMissingFiles(TabSet selectedSet, List<String> missingPaths) {
	
		if (selectedSet != null && this.draft != null) {
		
			final List<Integer> missingIndices = new ArrayList<>();
			
			if (selectedSet.filePaths != null) {
			
				for (int index = 0; index < selectedSet.filePaths.size(); index++) {
				
					if (containsPathIgnoreCase(missingPaths, selectedSet.filePaths.get(index))) {
					
						missingIndices.add(Integer.valueOf(index));
					}
				}
			}
			final int[] selectedIndices = new int[missingIndices.size()];
			
			for (int index = 0; index < missingIndices.size(); index++) {
			
				selectedIndices[index] = missingIndices.get(index).intValue();
			}
			final String pathToSelect = getPathToSelectAfterRemoval(selectedSet, selectedIndices, missingPaths);
			
			final List<String> removedPaths = this.draft.removeFilePaths(selectedSet, missingPaths);
			
			if (! removedPaths.isEmpty()) {
			
				refreshTabsModel(pathToSelect == null ? null : Collections.singletonList(pathToSelect));
			}
		}
	}
	
	/**
	 * Returns whether the stored path does not resolve to an existing file in the project.
	 *
	 * @param path the stored path to check.
	 *
	 * @return {@code true} when the file no longer exists.
	 */
	private boolean isMissingPath(String path) {
	
		final boolean result = ! TabSetService.storedFileExists(this.project, path);
		
		return result;
	}
	
	/**
	 * Returns the stored paths of the given tab set whose files no longer exist, in tab set order.
	 *
	 * @param tabSet the tab set to check, may be {@code null}.
	 *
	 * @return the missing stored paths, empty when all files exist or the tab set is {@code null}.
	 */
	private List<String> getMissingPaths(TabSet tabSet) {
	
		final List<String> storedPaths = tabSet == null ? null : tabSet.filePaths;
		
		final List<String> result = TabSetService.getMissingStoredPaths(this.project, storedPaths);
		
		return result;
	}
	
	/**
	 * Returns the stored path to select after removing the given tabs: the tab that followed the last removed one, or
	 * the tab immediately before the first removed one when none followed it, or the first surviving tab as a fallback.
	 *
	 * @param tabSet the tab set before the removal.<br>
	 *
	 * @param selectedIndices the selected tab indices before the removal, ascending.<br>
	 *
	 * @param removedPaths the stored paths being removed.
	 *
	 * @return the stored path to select after removal, or {@code null} when nothing remains.
	 */
	private static String getPathToSelectAfterRemoval(TabSet tabSet, int[] selectedIndices, List<String> removedPaths) {
	
		final String result;
		
		if (tabSet == null || tabSet.filePaths == null || selectedIndices.length == 0 || tabSet.filePaths.isEmpty()) {
		
			result = null;
		}
		else {
		
			final int lastSelected = selectedIndices[selectedIndices.length - 1];
			
			final int firstSelected = selectedIndices[0];
			
			if (lastSelected + 1 < tabSet.filePaths.size()) {
			
				result = tabSet.filePaths.get(lastSelected + 1);
			}
			else if (firstSelected - 1 >= 0) {
			
				result = tabSet.filePaths.get(firstSelected - 1);
			}
			else {
			
				String surviving = null;
				
				for (String path : tabSet.filePaths) {
				
					if (! containsPathIgnoreCase(removedPaths, path)) {
					
						surviving = path;
						
						break;
					}
				}
				result = surviving;
			}
		}
		return result;
	}
	
	/**
	 * Marks the single selected tab as the file active on open of the selected tab set.
	 */
	private void setSelectedTabOnOpen() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		final List<String> selectedPaths = getSelectedTabPaths();
		
		if (selectedSet != null && this.draft != null && selectedPaths.size() == 1) {
		
			final String selectedPath = selectedPaths.get(0);
			
			final boolean different = ! selectedPath.equalsIgnoreCase(selectedSet.selectedFilePath);
			
			if (different && this.draft.setSelectedFilePath(selectedSet, selectedPath)) {
			
				refreshTabsModel(selectedPaths);
			}
		}
	}
	
	/**
	 * Clears the file active on open of the selected tab set when the flagged tab is selected.
	 */
	private void clearSelectedTabOnOpen() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		final List<String> selectedPaths = getSelectedTabPaths();
		
		final String selectedOnOpenPath = selectedSet == null ? null : selectedSet.selectedFilePath;
		
		final boolean flaggedSelected = selectedOnOpenPath != null && containsPathIgnoreCase(selectedPaths, selectedOnOpenPath);
		
		if (this.draft != null && flaggedSelected) {
		
			this.draft.setSelectedFilePath(selectedSet, null);
			
			refreshTabsModel(selectedPaths);
		}
	}
	
	/**
	 * Updates the enabled state of the sets and tabs action buttons from the current selection and working copy.
	 */
	private void updateButtonStates() {
	
		final TabSet selectedSet = getSelectedTabSet();
		
		final boolean hasSet = selectedSet != null && this.draft != null;
		
		final List<String> selectedPaths = getSelectedTabPaths();
		
		final String selectedOnOpenPath = hasSet ? selectedSet.selectedFilePath : null;
		
		final boolean selectedIncludesOnOpen = selectedOnOpenPath != null && containsPathIgnoreCase(selectedPaths, selectedOnOpenPath);
		
		final boolean selectedIsOnOpen = selectedPaths.size() == 1 && selectedIncludesOnOpen;
		
		this.renameSetButton.setEnabled(hasSet);
		
		this.deleteSetButton.setEnabled(hasSet);
		
		this.tabsList.setEnabled(hasSet);
		
		this.setSelectedOnOpenButton.setEnabled(hasSet && selectedPaths.size() == 1 && ! selectedIsOnOpen);
		
		this.clearSelectedOnOpenButton.setEnabled(hasSet && selectedIncludesOnOpen);
		
		this.removeMissingFilesButton.setEnabled(hasSet && ! getMissingPaths(selectedSet).isEmpty());
		
		if (this.tabsToolbar != null) {
		
			this.tabsToolbar.updateActionsAsync();
		}
	}
	
	/**
	 * Selects the radio button matching the given membership display mode.
	 *
	 * @param display the membership display mode to select.
	 */
	private void selectMembershipDisplay(MembershipDisplay display) {
	
		if (display == MembershipDisplay.CAPTION_ONLY) {
		
			this.captionOnlyRadio.setSelected(true);
		}
		else if (display == MembershipDisplay.BOTH) {
		
			this.bothRadio.setSelected(true);
		}
		else {
		
			this.tooltipOnlyRadio.setSelected(true);
		}
	}
	
	/**
	 * Returns the membership display mode selected in the radio group.
	 *
	 * @return the selected membership display mode, defaulting to tooltip only.
	 */
	private MembershipDisplay getSelectedMembershipDisplay() {
	
		final MembershipDisplay result;
		
		if (this.captionOnlyRadio.isSelected()) {
		
			result = MembershipDisplay.CAPTION_ONLY;
		}
		else if (this.bothRadio.isSelected()) {
		
			result = MembershipDisplay.BOTH;
		}
		else {
		
			result = MembershipDisplay.TOOLTIP_ONLY;
		}
		return result;
	}
	
	/**
	 * Returns whether the replacing open mode radio is selected.
	 *
	 * @return {@code true} for replacing mode, {@code false} for additive mode.
	 */
	private boolean isReplaceModeSelected() {
	
		final boolean result = this.replaceModeRadio.isSelected();
		
		return result;
	}
	
	/**
	 * Updates the caption format field enabled state and the caption preview when the membership display changes or
	 * the format text is edited.
	 */
	private void onMembershipDisplayChanged() {
	
		this.captionFormatField.setEnabled(! this.tooltipOnlyRadio.isSelected());
		
		updateCaptionPreview();
	}
	
	/**
	 * Updates the caption preview label using a sample file name and sample set names.
	 */
	private void updateCaptionPreview() {
	
		if (this.captionPreviewLabel != null && this.captionFormatField != null) {
		
			final String preview = TabSetTabTooltipProvider.formatCaption(this.captionFormatField.getText(), "Main.java", Arrays.asList("Work", "Review"));
			
			this.captionPreviewLabel.setText("Preview: " + preview);
		}
	}
	
	/**
	 * Returns whether a list of paths contains a path equal ignoring case.
	 *
	 * @param paths the paths to search.<br>
	 *
	 * @param path the path to look for.
	 *
	 * @return {@code true} when a matching path is found.
	 */
	private static boolean containsPathIgnoreCase(List<String> paths, String path) {
	
		boolean result = false;
		
		for (String candidate : paths) {
		
			if (candidate != null && candidate.equalsIgnoreCase(path)) {
			
				result = true;
				
				break;
			}
		}
		return result;
	}
	
	/**
	 * Escapes the HTML special characters of a text for use in the tabs list renderer and tooltips.
	 *
	 * @param text the text to escape.
	 *
	 * @return the escaped text.
	 */
	private static String escapeHtml(String text) {
	
		final String result = text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
		
		return result;
	}
	
	/**
	 * Creates a titled section border with small inner padding.
	 *
	 * @param title the section title.
	 *
	 * @return the compound border.
	 */
	private static Border createSectionBorder(String title) {
	
		final Border result = BorderFactory.createCompoundBorder(BorderFactory.createTitledBorder(title), BorderFactory.createEmptyBorder(4, 4, 4, 4));
		
		return result;
	}
	
}
