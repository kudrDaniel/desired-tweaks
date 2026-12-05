package ru.duckcoder.desiredseries.desiredtweaks.client.gui;

import ru.duckcoder.desiredseries.desiredtweaks.core.DTServerConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DTOreRulesEditorScreen extends OptionsSubScreen {
    private final List<String> workingList;
    private String currentParentName;
    private final Runnable onSave;
    private final Screen rootParent;

    private EditBox nameBox, idBox, tagBox, colorBox;
    private StringWidget colorLabel, nameErrorLabel;

    public DTOreRulesEditorScreen(Screen parent, ModConfigSpec.ConfigValue<List<? extends String>> listConfig) {
        this(parent, new ArrayList<>(listConfig.get()), null, (list) -> {
            @SuppressWarnings("unchecked")
            ModConfigSpec.ConfigValue<List<String>> casted = (ModConfigSpec.ConfigValue<List<String>>) (Object) listConfig;
            casted.set(list);
            DTServerConfig.SPEC.save();
        });
    }

    private DTOreRulesEditorScreen(Screen rootParent, List<String> workingList, String currentParentName,
            Consumer<List<String>> saveCallback) {
        super(rootParent, Minecraft.getInstance().options, Component.empty()); // Передаем пустой заголовок, он
                                                                               // переопределится в getTitle()
        this.rootParent = rootParent;
        this.workingList = workingList;
        this.currentParentName = currentParentName;
        this.onSave = () -> saveCallback.accept(workingList);
    }

    @Override
    public Component getTitle() {
        return currentParentName == null
                ? Component.translatable("desiredtweaks.configuration.ore_rule_editor.root_title")
                : Component.translatable("desiredtweaks.configuration.ore_rule_editor.node_title", currentParentName);
    }

    @Override
    protected void addOptions() {
        if (list == null)
            return;
        list.clearEntries();

        if (currentParentName != null) {
            String currentRule = findRule(currentParentName);
            if (currentRule != null) {
                String idStr = extract(currentRule, "id");
                String tagStr = extract(currentRule, "tag");
                String colorStr = extract(currentRule, "color");

                nameBox = new EditBox(font, 150, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.node_name.hint"));
                nameBox.setMaxLength(64);
                nameBox.setValue(currentParentName);
                nameErrorLabel = new StringWidget(120, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.node_name"), font);

                nameBox.setResponder(s -> {
                    String newName = s.trim();
                    if (newName.isEmpty()) {
                        nameErrorLabel.setMessage(Component.translatable("desiredtweaks.configuration.ore_rule_editor.node_name")
                                .append(" ")
                                .append(Component.translatable("desiredtweaks.configuration.ore_rule_editor.error.empty").withStyle(ChatFormatting.RED)));
                        return;
                    }
                    if (!newName.equals(currentParentName) && findRule(newName) != null) {
                        nameErrorLabel.setMessage(Component.translatable("desiredtweaks.configuration.ore_rule_editor.node_name")
                                .append(" ")
                                .append(Component.translatable("desiredtweaks.configuration.ore_rule_editor.error.duplicate").withStyle(ChatFormatting.RED)));
                        return;
                    }
                    nameErrorLabel.setMessage(Component.translatable("desiredtweaks.configuration.ore_rule_editor.node_name"));
                    if (!newName.equals(currentParentName)) {
                        renameNode(currentParentName, newName);
                        this.currentParentName = newName;
                    }
                });

                idBox = new EditBox(font, 150, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.block_ids.hint"));
                idBox.setMaxLength(512);
                idBox.setValue(idStr);

                tagBox = new EditBox(font, 150, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.block_tags.hint"));
                tagBox.setMaxLength(512);
                tagBox.setValue(tagStr);

                colorBox = new EditBox(font, 150, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.color.hint"));
                colorBox.setMaxLength(7);
                colorBox.setValue(colorStr);
                colorLabel = new StringWidget(120, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.color"), font);

                colorBox.setResponder(s -> {
                    String trimmed = s.trim();
                    if (trimmed.isEmpty()) {
                        colorLabel.setMessage(Component.translatable("desiredtweaks.configuration.ore_rule_editor.color"));
                        colorBox.setTextColor(EditBox.DEFAULT_TEXT_COLOR);
                        saveCurrentRule();
                    } else if (isValidHex(trimmed)) {
                        MutableComponent text = Component.translatable("desiredtweaks.configuration.ore_rule_editor.color")
                                .append(" ")
                                .append(Component.literal("■").withStyle(style -> style.withColor(parseHex(trimmed))));
                        colorLabel.setMessage(text);
                        colorBox.setTextColor(EditBox.DEFAULT_TEXT_COLOR);
                        saveCurrentRule();
                    } else {
                        colorLabel.setMessage(Component.translatable("desiredtweaks.configuration.ore_rule_editor.color")
                                .append(" ")
                                .append(Component.literal("■").withStyle(ChatFormatting.RED)));
                        colorBox.setTextColor(0xFFFF0000);
                    }
                });
                colorBox.setValue(colorBox.getValue());

                idBox.setResponder(s -> {
                    if (!s.isEmpty())
                        tagBox.setValue("");
                    saveCurrentRule();
                });
                tagBox.setResponder(s -> {
                    if (!s.isEmpty())
                        idBox.setValue("");
                    saveCurrentRule();
                });

                list.addSmall(nameErrorLabel, nameBox);
                list.addSmall(new StringWidget(120, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.block_ids"), font), idBox);
                list.addSmall(new StringWidget(120, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.block_tags"), font), tagBox);
                list.addSmall(colorLabel, colorBox);

                list.addSmall(new StringWidget(260, 20, Component.translatable("desiredtweaks.configuration.ore_rule_editor.children_header"), font), null);
            }
        }

        for (String rule : workingList) {
            String ruleParent = extract(rule, "parent");
            String ruleName = extract(rule, "name");

            if ((currentParentName == null && ruleParent.isEmpty()) ||
                    (currentParentName != null && currentParentName.equals(ruleParent))) {

                Button navBtn = Button.builder(Component.literal(ruleName), b -> {
                    minecraft.gui.setScreen(new DTOreRulesEditorScreen(rootParent, workingList, ruleName, (l) -> this.onSave.run()));
                }).width(150).build();

                Button delBtn = Button.builder(Component.literal("X"), b -> {
                    removeNodeAndChildren(ruleName);
                    minecraft.gui.setScreen(new DTOreRulesEditorScreen(rootParent, workingList, currentParentName, (l) -> this.onSave.run()));
                }).width(20).build();

                list.addSmall(navBtn, delBtn);
            }
        }
    }

    private void renameNode(String oldName, String newName) {
        String escapedOld = java.util.regex.Pattern.quote(oldName);
        for (int i = 0; i < workingList.size(); i++) {
            String rule = workingList.get(i);
            if (oldName.equals(extract(rule, "name"))) {
                rule = rule.replaceFirst("(?<=^|;\\s*)name=" + escapedOld + "(?=;|$)", "name=" + newName);
                workingList.set(i, rule);
            }
            if (oldName.equals(extract(rule, "parent"))) {
                rule = rule.replaceFirst("(?<=^|;\\s*)parent=" + escapedOld + "(?=;|$)", "parent=" + newName);
                workingList.set(i, rule);
            }
        }
    }

    private boolean isValidHex(String s) {
        return s.matches("^#[0-9A-Fa-f]{6}$");
    }

    private int parseHex(String s) {
        try {
            return 0xFF000000 | Integer.parseInt(s.substring(1), 16);
        } catch (NumberFormatException e) {
            return 0xFFFFFFFF;
        }
    }

    private void saveCurrentRule() {
        int index = findRuleIndex(currentParentName);
        if (index == -1)
            return;

        String currentColor = colorBox.getValue().trim();
        if (!currentColor.isEmpty() && !isValidHex(currentColor))
            return;

        StringBuilder sb = new StringBuilder();
        sb.append("name=").append(currentParentName).append(";");

        String parent = extract(workingList.get(index), "parent");
        if (!parent.isEmpty())
            sb.append(" parent=").append(parent).append(";");

        if (!idBox.getValue().trim().isEmpty())
            sb.append(" id=").append(idBox.getValue().trim()).append(";");
        else if (!tagBox.getValue().trim().isEmpty())
            sb.append(" tag=").append(tagBox.getValue().trim()).append(";");

        if (!currentColor.isEmpty())
            sb.append(" color=").append(currentColor).append(";");

        workingList.set(index, sb.toString());
    }

    @Override
    protected void addFooter() {
        LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));

        footer.addChild(Button.builder(Component.translatable("desiredtweaks.configuration.ore_rule_editor.add_child"), b -> {
            String newName = "rule_" + (workingList.size() + 1);
            String parentStr = currentParentName != null ? "; parent=" + currentParentName : "";
            String newRule = "name=" + newName + parentStr + "; id=minecraft:stone; color=#FFFFFF";
            workingList.add(newRule);
            minecraft.gui.setScreen(
                    new DTOreRulesEditorScreen(rootParent, workingList, currentParentName, (l) -> this.onSave.run()));
        }).width(100).build());

        footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> {
            this.onSave.run();
            minecraft.gui.setScreen(rootParent);
        }).width(100).build());

        if (currentParentName != null) {
            footer.addChild(Button.builder(CommonComponents.GUI_BACK, b -> {
                String currentRule = findRule(currentParentName);
                String parentOfCurrent = currentRule != null ? extract(currentRule, "parent") : "";
                String targetParent = parentOfCurrent.isEmpty() ? null : parentOfCurrent;
                minecraft.gui.setScreen(
                        new DTOreRulesEditorScreen(rootParent, workingList, targetParent, (l) -> this.onSave.run()));
            }).width(60).build());
        }
    }

    private int findRuleIndex(String name) {
        for (int i = 0; i < workingList.size(); i++) {
            if (name.equals(extract(workingList.get(i), "name")))
                return i;
        }
        return -1;
    }

    private String findRule(String name) {
        int idx = findRuleIndex(name);
        return idx != -1 ? workingList.get(idx) : null;
    }

    private void removeNodeAndChildren(String nodeName) {
        workingList.removeIf(rule -> nodeName.equals(extract(rule, "name")));
        List<String> children = new ArrayList<>();
        for (String rule : workingList) {
            if (nodeName.equals(extract(rule, "parent"))) {
                children.add(extract(rule, "name"));
            }
        }
        for (String child : children) {
            removeNodeAndChildren(child);
        }
    }

    private String extract(String rule, String key) {
        for (String part : rule.split(";")) {
            part = part.trim();
            if (part.startsWith(key + "="))
                return part.substring(key.length() + 1);
        }
        return "";
    }
}