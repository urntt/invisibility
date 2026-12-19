package com.urntt.invisibility.config;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Edits a list of text entries, such as the server list or the entity list, modeled after vanilla's game rule screen:
 * "Done" saves and is disabled while an entry is invalid, and "Cancel" or Escape discards the changes. Blank entries
 * are dropped when saving.
 */
public final class StringListScreen extends Screen {
	private static final Component ADD = Component.translatable(SettingKeys.LIST_ADD);
	private static final Component REMOVE = Component.translatable(SettingKeys.LIST_REMOVE);
	private static final int INVALID_TEXT_COLOR = 0xFFFF0000;
	private static final int ROW_WIDTH = 310;
	private static final int ROW_HEIGHT = 24;
	private static final int REMOVE_BUTTON_WIDTH = 50;
	private static final int SPACING = 4;

	/**
	 * What a list screen edits.
	 *
	 * @param title     the screen's title
	 * @param subtitle  a line below the title that says what the list is used for
	 * @param hint      grey text shown in an empty entry
	 * @param entryName the narrated name of an entry's text box
	 * @param maxLength the longest entry the text boxes accept
	 * @param isValid   whether a non-blank entry may be saved
	 * @param entries   the entries to start with
	 * @param save      receives the trimmed, non-blank entries when the player presses "Done"
	 */
	public record Spec(
			Component title,
			Component subtitle,
			Component hint,
			Component entryName,
			int maxLength,
			Predicate<String> isValid,
			List<String> entries,
			Consumer<List<String>> save) {
	}

	private final Screen parent;
	private final Spec spec;
	private final HeaderAndFooterLayout layout;
	private final Set<ListEntry> invalidEntries = new HashSet<>();
	private @Nullable EntryList entryList;
	private @Nullable Button doneButton;

	public StringListScreen(final Screen parent, final Spec spec) {
		super(spec.title());
		this.parent = parent;
		this.spec = spec;
		this.layout = new HeaderAndFooterLayout(this, 12 + 9 + SPACING + 9, 33);
	}

	@Override
	protected void init() {
		LinearLayout header = this.layout.addToHeader(LinearLayout.vertical().spacing(SPACING));
		header.defaultCellSetting().alignHorizontallyCenter();
		header.addChild(new StringWidget(this.spec.title(), this.font));
		header.addChild(new StringWidget(this.spec.subtitle().copy().withStyle(ChatFormatting.GRAY), this.font));

		this.invalidEntries.clear();
		this.entryList = this.layout.addToContents(new EntryList(this.spec.entries()));

		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
		footer.addChild(Button.builder(ADD, button -> this.addEntry()).width(100).build());
		this.doneButton = footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> this.saveAndClose())
				.width(100).build());
		footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, button -> this.onClose()).width(100).build());

		this.layout.visitWidgets(this::addRenderableWidget);
		this.repositionElements();
		this.updateDoneButton();
	}

	@Override
	protected void repositionElements() {
		this.layout.arrangeElements();
		if (this.entryList != null) {
			this.entryList.updateSize(this.width, this.layout);
		}
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}

	private void saveAndClose() {
		if (this.entryList != null) {
			this.spec.save().accept(this.entryList.children().stream()
					.map(ListEntry::text)
					.filter(text -> !text.isEmpty())
					.toList());
		}
		this.onClose();
	}

	private void addEntry() {
		if (this.entryList == null) {
			return;
		}
		ListEntry entry = this.entryList.add("");
		this.setFocused(this.entryList);
		this.entryList.setFocused(entry);
		entry.setFocused(entry.textBox);
	}

	private void updateValidity(final ListEntry entry, final boolean valid) {
		if (valid) {
			this.invalidEntries.remove(entry);
		} else {
			this.invalidEntries.add(entry);
		}
		this.updateDoneButton();
	}

	private void updateDoneButton() {
		if (this.doneButton != null) {
			this.doneButton.active = this.invalidEntries.isEmpty();
		}
	}

	private final class EntryList extends ContainerObjectSelectionList<ListEntry> {
		private EntryList(final List<String> entries) {
			super(Minecraft.getInstance(), StringListScreen.this.width, StringListScreen.this.layout.getContentHeight(),
					StringListScreen.this.layout.getHeaderHeight(), ROW_HEIGHT);
			entries.forEach(this::add);
		}

		private ListEntry add(final String text) {
			ListEntry entry = new ListEntry(text);
			this.addEntry(entry);
			this.scrollToEntry(entry);
			return entry;
		}

		private void remove(final ListEntry entry) {
			StringListScreen.this.updateValidity(entry, true);
			this.removeEntry(entry);
		}

		@Override
		public int getRowWidth() {
			return ROW_WIDTH;
		}
	}

	private final class ListEntry extends ContainerObjectSelectionList.Entry<ListEntry> {
		private final EditBox textBox;
		private final Button removeButton;

		private ListEntry(final String text) {
			this.textBox = new EditBox(StringListScreen.this.font, ROW_WIDTH - REMOVE_BUTTON_WIDTH - SPACING, 20,
					StringListScreen.this.spec.entryName());
			this.textBox.setMaxLength(StringListScreen.this.spec.maxLength());
			this.textBox.setHint(StringListScreen.this.spec.hint().copy().withStyle(EditBox.SEARCH_HINT_STYLE));
			this.textBox.setValue(text);
			this.textBox.setResponder(this::validate);
			this.validate(text);
			this.removeButton = Button.builder(REMOVE, button -> {
				if (StringListScreen.this.entryList != null) {
					StringListScreen.this.entryList.remove(this);
				}
			}).width(REMOVE_BUTTON_WIDTH).build();
		}

		/** The trimmed text; blank entries are dropped when saving. */
		private String text() {
			return this.textBox.getValue().trim();
		}

		private void validate(final String text) {
			boolean valid = text.isBlank() || StringListScreen.this.spec.isValid().test(text.trim());
			this.textBox.setTextColor(valid ? EditBox.DEFAULT_TEXT_COLOR : INVALID_TEXT_COLOR);
			StringListScreen.this.updateValidity(this, valid);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.textBox, this.removeButton);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.textBox, this.removeButton);
		}

		@Override
		public void extractContent(final GuiGraphicsExtractor graphics, final boolean hovered) {
			this.textBox.setPosition(this.getContentX(), this.getContentY());
			this.removeButton.setPosition(this.getContentRight() - REMOVE_BUTTON_WIDTH, this.getContentY());
			this.textBox.extractRenderState(graphics);
			this.removeButton.extractRenderState(graphics);
		}
	}
}
