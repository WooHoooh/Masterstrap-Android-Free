package com.masterstrap.rbx.UI.Elements.Settings.Pages;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.masterstrap.rbx.FlagStore;
import com.masterstrap.rbx.GamePresets;
import com.masterstrap.rbx.R;

import java.util.ArrayList;
import java.util.List;

/** Game presets page. Each card applies/clears real flags in the active flag set. */
public class GamesFragment extends Fragment {

    private LinearLayout content;
    private final List<Card> cards = new ArrayList<>();

    private static final class Card {
        GamePresets.Game game;
        TextView status;
        TextView action;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_games, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((TextView) view.findViewById(R.id.textview_description)).setText(R.string.games_intro);
        content = view.findViewById(R.id.linear_content);
        buildCards();
    }

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    private void buildCards() {
        cards.clear();
        content.removeAllViews();
        Context context = requireContext();
        for (GamePresets.Game game : GamePresets.games()) {
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            int pad = dp(12);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cardParams.bottomMargin = dp(10);
            card.setLayoutParams(cardParams);

            ImageView thumbnail = new ImageView(context);
            thumbnail.setImageResource(game.thumbnailRes);
            thumbnail.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumbnail.setContentDescription(getString(game.nameRes));
            LinearLayout.LayoutParams thumbParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(96));
            card.addView(thumbnail, thumbParams);

            LinearLayout titleRow = new LinearLayout(context);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams titleRowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleRowParams.topMargin = dp(8);
            titleRow.setLayoutParams(titleRowParams);

            TextView name = new TextView(context);
            name.setText(game.nameRes);
            name.setTextColor(ContextCompat.getColor(context, R.color.textPrimary));
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            titleRow.addView(name);

            TextView badge = new TextView(context);
            badge.setText(game.badgeRes);
            badge.setTextColor(ContextCompat.getColor(context, R.color.textSecondary));
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            badge.setBackgroundResource(R.drawable.bg_chip);
            badge.setPadding(dp(8), dp(3), dp(8), dp(3));
            LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeParams.setMarginStart(dp(8));
            titleRow.addView(badge, badgeParams);
            card.addView(titleRow);

            TextView desc = new TextView(context);
            desc.setText(game.descRes);
            desc.setTextColor(ContextCompat.getColor(context, R.color.textSecondary));
            desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            descParams.topMargin = dp(4);
            card.addView(desc, descParams);

            TextView count = new TextView(context);
            count.setText(getString(R.string.game_flag_count, game.flags.size()));
            count.setTextColor(ContextCompat.getColor(context, R.color.textMuted));
            count.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            countParams.topMargin = dp(4);
            card.addView(count, countParams);

            Card holder = new Card();
            holder.game = game;

            holder.status = new TextView(context);
            holder.status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            statusParams.topMargin = dp(6);
            card.addView(holder.status, statusParams);

            holder.action = new TextView(context);
            holder.action.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            holder.action.setTypeface(Typeface.DEFAULT_BOLD);
            holder.action.setGravity(Gravity.CENTER);
            holder.action.setPadding(dp(12), dp(8), dp(12), dp(8));
            holder.action.setClickable(true);
            holder.action.setFocusable(true);
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            actionParams.topMargin = dp(8);
            card.addView(holder.action, actionParams);

            holder.action.setOnClickListener(v -> toggle(holder.game));
            cards.add(holder);
            content.addView(card);
        }
        updateCards();
    }

    private void toggle(GamePresets.Game game) {
        FlagStore store = FlagStore.get();
        boolean active = GamePresets.isActive(store, game);
        if (active) {
            GamePresets.clear(store, game);
            Toast.makeText(requireContext(), R.string.game_cleared_toast, Toast.LENGTH_SHORT).show();
        } else {
            GamePresets.apply(store, game);
            Toast.makeText(requireContext(), R.string.game_applied_toast, Toast.LENGTH_SHORT).show();
        }
        updateCards();
    }

    private void updateCards() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        FlagStore store = FlagStore.get();
        for (Card card : cards) {
            boolean active = GamePresets.isActive(store, card.game);
            card.status.setText(active
                    ? context.getString(R.string.game_active) + " · " + context.getString(R.string.game_flag_count, card.game.flags.size())
                    : context.getString(R.string.game_inactive));
            card.status.setTextColor(ContextCompat.getColor(context, active ? R.color.success : R.color.textMuted));
            card.action.setText(active ? R.string.game_clear : R.string.game_apply);
            card.action.setBackgroundResource(active ? R.drawable.bg_chip : R.drawable.bg_primary_button);
            card.action.setTextColor(ContextCompat.getColor(context,
                    active ? R.color.textSecondary : R.color.textOnPrimary));
        }
    }
}
