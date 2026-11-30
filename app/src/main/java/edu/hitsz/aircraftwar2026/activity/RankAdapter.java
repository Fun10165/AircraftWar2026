package edu.hitsz.aircraftwar2026.activity;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.dao.ScoreRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom BaseAdapter with ViewHolder for ListView leaderboard rows.
 * Highlights #1 in gold and supports row deletion in local SQLite mode.
 */
public class RankAdapter extends BaseAdapter {

    public interface OnDeleteClickListener {
        void onDeleteClick(int position, ScoreRecord record);
    }

    private final LayoutInflater inflater;
    private final List<ScoreRecord> records = new ArrayList<>();
    private final OnDeleteClickListener deleteListener;
    private boolean showDeleteButton = true;

    public RankAdapter(Context context, List<ScoreRecord> initialRecords, OnDeleteClickListener deleteListener) {
        this.inflater = LayoutInflater.from(context);
        this.deleteListener = deleteListener;
        if (initialRecords != null) {
            this.records.addAll(initialRecords);
        }
    }

    public void setData(List<ScoreRecord> newRecords, boolean allowDelete) {
        this.records.clear();
        if (newRecords != null) {
            this.records.addAll(newRecords);
        }
        this.showDeleteButton = allowDelete;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return records.size();
    }

    @Override
    public ScoreRecord getItem(int position) {
        return records.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_rank, parent, false);
            holder = new ViewHolder();
            holder.root = convertView.findViewById(R.id.rank_row_root);
            holder.tvRankNo = convertView.findViewById(R.id.tv_rank_no);
            holder.tvPlayerName = convertView.findViewById(R.id.tv_player_name);
            holder.tvRecordTime = convertView.findViewById(R.id.tv_record_time);
            holder.tvScore = convertView.findViewById(R.id.tv_score);
            holder.btnDelete = convertView.findViewById(R.id.btn_delete_row);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        ScoreRecord rec = records.get(position);
        int rank = position + 1;
        holder.tvRankNo.setText(String.valueOf(rank));
        holder.tvPlayerName.setText(rec.getPlayerName());
        holder.tvRecordTime.setText(rec.getFormattedRecordTime());
        holder.tvScore.setText(String.valueOf(rec.getScore()));

        if (rank == 1) {
            holder.root.setBackgroundColor(Color.parseColor("#2B355B"));
            holder.tvRankNo.setTextColor(Color.parseColor("#FFB703"));
            holder.tvScore.setTextColor(Color.parseColor("#FFB703"));
        } else {
            holder.root.setBackgroundColor(Color.parseColor("#1C2541"));
            holder.tvRankNo.setTextColor(Color.parseColor("#B0BEC5"));
            holder.tvScore.setTextColor(Color.parseColor("#5BC0BE"));
        }

        holder.btnDelete.setVisibility(showDeleteButton ? View.VISIBLE : View.GONE);
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDeleteClick(position, rec);
            }
        });

        return convertView;
    }

    private static class ViewHolder {
        View root;
        TextView tvRankNo;
        TextView tvPlayerName;
        TextView tvRecordTime;
        TextView tvScore;
        Button btnDelete;
    }
}
