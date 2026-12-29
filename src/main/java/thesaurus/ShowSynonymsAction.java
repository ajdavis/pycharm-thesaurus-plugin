package thesaurus;

import com.intellij.codeInsight.hint.HintManager;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.ui.popup.JBPopupFactory;
import com.intellij.util.concurrency.AppExecutorUtil;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

public final class ShowSynonymsAction extends AnAction implements DumbAware {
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
        int start = selection.getSelectionStart();
        int end = selection.getSelectionEnd();
        ReadAction.nonBlocking(() -> Thesaurus.synonyms(word.strip()))
                .expireWhen(editor::isDisposed)
                .finishOnUiThread(ModalityState.defaultModalityState(),
                        synonyms -> show(editor, word, start, end, synonyms))
                .submit(AppExecutorUtil.getAppExecutorService());
    }

    private static void show(Editor editor, String word, int start, int end, List<String> synonyms) {
        if (synonyms.isEmpty()) {
            HintManager.getInstance().showInformationHint(editor, "No synonyms found");
            return;
        }
        JBPopupFactory.getInstance()
                .createPopupChooserBuilder(synonyms.stream()
                        .map(synonym -> Thesaurus.matchCase(word.strip(), synonym))
                        .distinct()
                        .toList())
                .setTitle("Synonyms for \u201c" + word.strip() + "\u201d")
                .setItemChosenCallback(synonym -> WriteCommandAction.runWriteCommandAction(editor.getProject(),
                        () -> editor.getDocument().replaceString(start, end, word.replace(word.strip(), synonym))))
                .createPopup()
                .showInBestPositionFor(editor);
    }
}
