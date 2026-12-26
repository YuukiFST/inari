package inari;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Search over every setting. A result opens its screen at the setting itself. */
final class Find extends BaseAdapter implements TextWatcher {
    private final Activity activity;
    private final Dialog dialog;
    private final TextView none;
    private final ListView list;
    private List<Index.Entry> all = new ArrayList<>(), shown = new ArrayList<>();
    private String asked = "";

    @SuppressWarnings("deprecation")  // the replacement for the resize flag needs Android 11
    private Find(Activity activity) {
        this.activity = activity;
        dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar);
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(activity);
        top.setGravity(Gravity.CENTER_VERTICAL);
        View back = Deck.button(activity, Icon.BACK, "Back", dialog::dismiss);
        top.addView(back, new LinearLayout.LayoutParams(Look.dp(page, 48), -1));
        EditText box = new EditText(activity);
        Look.text(box, 17, Look.WHITE, Look.regular(activity));
        box.setHint("Search settings");
        box.setHintTextColor(Look.MUTED);
        box.setBackground(null);
        box.setPadding(0, 0, Look.dp(page, Look.SIDE), 0);
        box.setSingleLine();
        box.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        box.setTypeface(Look.regular(activity));  // the input type resets it
        box.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        box.addTextChangedListener(this);
        top.addView(box, new LinearLayout.LayoutParams(0, -1, 1));
        page.addView(top, new LinearLayout.LayoutParams(-1, Look.dp(page, 48)));
        none = new TextView(activity);
        Look.text(none, 14, Look.MUTED, Look.regular(activity));
        none.setPadding(Look.dp(page, Look.SIDE), Look.dp(page, 18), Look.dp(page, Look.SIDE), 0);
        none.setText("No setting with these words");
        none.setVisibility(View.GONE);
        page.addView(none);
        list = new ListView(activity);
        list.setDivider(null);
        list.setVerticalScrollBarEnabled(false);
        list.setAdapter(this);
        page.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));
        dialog.setContentView(page);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Look.INK));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        window.setWindowAnimations(android.R.style.Animation_Toast);
        dialog.show();
        box.requestFocus();
        new Thread(() -> {
            List<Index.Entry> read = Index.read(activity);
            page.post(() -> {
                all = read;
                look();
            });
        }, "inari-index").start();
    }

    static void open(Activity activity) {
        new Find(activity);
    }

    /** Every word has to be there. Names that start with the text come first, then names that hold it. */
    private void look() {
        List<List<Index.Entry>> ranks = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ranks.add(new ArrayList<>());
        }
        for (Index.Entry entry : all) {
            boolean fits = true;
            for (String word : asked.split("\\s+")) {
                fits &= entry.words.contains(word);
            }
            if (fits) {
                String title = Index.plain(entry.title);
                ranks.get(title.startsWith(asked) ? 0 : title.contains(asked) ? 1 : 2).add(entry);
            }
        }
        shown = new ArrayList<>();
        for (List<Index.Entry> rank : ranks) {
            shown.addAll(rank);
        }
        Look.show(none, shown.isEmpty() && !all.isEmpty());
        notifyDataSetChanged();
        list.setSelection(0);
    }

    @Override
    public void afterTextChanged(Editable text) {
        asked = Index.plain(text.toString().trim());
        look();
    }

    @Override
    public void beforeTextChanged(CharSequence text, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence text, int start, int before, int count) {}

    @Override
    public int getCount() {
        return shown.size();
    }

    @Override
    public Object getItem(int position) {
        return shown.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View old, ViewGroup parent) {
        LinearLayout row = old == null ? Deck.row(activity, null) : (LinearLayout) old;
        Index.Entry entry = shown.get(position);
        TextView name = (TextView) row.getChildAt(0), place = (TextView) row.getChildAt(1);
        name.setText(entry.title);
        name.setMaxLines(1);
        name.setEllipsize(TextUtils.TruncateAt.END);
        place.setText(entry.place);
        row.setOnClickListener(view -> {
            Options.open(activity, entry.screen, entry.place, entry.key);
            dialog.dismiss();
        });
        return row;
    }
}
