package thesaurus;

import com.intellij.codeInsight.hint.HintManager;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.Application;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.RangeMarker;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.ui.popup.IPopupChooserBuilder;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.HTMLEditorKitBuilder;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;

import javax.swing.JComponent;
import javax.swing.JEditorPane;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ShowSynonymsAction extends AnAction implements DumbAware {
    private static final Logger LOG = Logger.getInstance(ShowSynonymsAction.class);

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.BGT;
    }

    @Override
    public void update(@NotNull AnActionEvent event) {
        event.getPresentation().setEnabledAndVisible(event.getData(CommonDataKeys.EDITOR) != null);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Editor editor = Objects.requireNonNull(event.getData(CommonDataKeys.EDITOR));
        SelectionModel selection = editor.getSelectionModel();
        if (!selection.hasSelection()) {
            selection.selectWordAtCaret(true);
        }
        String word = selection.getSelectedText();
        if (word == null) {
            return;
        }
        RangeMarker range = editor.getDocument()
                .createRangeMarker(selection.getSelectionStart(), selection.getSelectionEnd());
        Application application = ApplicationManager.getApplication();
        application.executeOnPooledThread(() -> {
            Result result = lookup(word.strip());
            application.invokeLater(() -> {
                if (!editor.isDisposed() && range.isValid()) {
                    show(editor, word, range, result);
                }
            });
        });
    }

    private record Result(List<String> synonyms, List<Wiktionary.Definition> definitions, boolean offline) {}

    private static Result lookup(String word) {
        Wiktionary.Entry entry = Wiktionary.Entry.EMPTY;
        boolean offline = false;
        try {
            entry = Wiktionary.lookup(word);
        } catch (IOException e) {
            LOG.warn("Wiktionary lookup failed", e);
            offline = true;
        }
        List<String> synonyms = Stream.concat(Thesaurus.synonyms(word).stream(), entry.synonyms().stream())
                .filter(synonym -> !synonym.equalsIgnoreCase(word))
                .map(synonym -> Thesaurus.matchCase(word, synonym))
                .distinct()
                .toList();
        return new Result(synonyms, entry.definitions(), offline);
    }

    private static void show(Editor editor, String word, RangeMarker range, Result result) {
        if (result.synonyms().isEmpty() && result.definitions().isEmpty()) {
            HintManager.getInstance().showInformationHint(editor,
                    result.offline() ? "Nothing found (Wiktionary unavailable)" : "Nothing found");
            return;
        }
        IPopupChooserBuilder<String> popup = JBPopupFactory.getInstance()
                .createPopupChooserBuilder(result.synonyms())
                .setTitle("Synonyms for \u201c" + word.strip() + "\u201d")
                .setItemChosenCallback(synonym -> WriteCommandAction.runWriteCommandAction(editor.getProject(),
                        () -> editor.getDocument().replaceString(range.getStartOffset(), range.getEndOffset(),
                                word.replace(word.strip(), synonym))));
        if (!result.definitions().isEmpty()) {
            popup.setAdvertiser(definitionsPane(result.definitions()));
        }
        if (result.offline()) {
            popup.setAdText("Wiktionary unavailable");
        }
        popup.createPopup().showInBestPositionFor(editor);
    }

    private static JComponent definitionsPane(List<Wiktionary.Definition> definitions) {
        String html = definitions.stream()
                .map(definition -> "<p><i>" + StringUtil.escapeXmlEntities(definition.partOfSpeech())
                        + "</i> " + StringUtil.escapeXmlEntities(definition.text()) + "</p>")
                .collect(Collectors.joining("", "<html>", "</html>"));
        JEditorPane pane = new JEditorPane();
        pane.setEditorKit(HTMLEditorKitBuilder.simple());
        pane.setText(html);
        pane.setEditable(false);
        pane.setCaretPosition(0);
        JBScrollPane scroll = new JBScrollPane(pane);
        scroll.setPreferredSize(JBUI.size(420, 180));
        return scroll;
    }
}
