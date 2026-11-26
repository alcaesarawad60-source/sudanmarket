package sd.sudan.market;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class ListingAdapter extends RecyclerView.Adapter<ListingAdapter.ViewHolder> {

    private final List<Listing> items = new ArrayList<>();

    public void setItems(List<Listing> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_listing, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Listing item = items.get(position);
        holder.tvCategory.setText(item.category != null ? item.category : "عام");
        holder.tvCity.setText(item.city != null ? item.city : "السودان");
        holder.tvTitle.setText(item.title != null ? item.title : "");
        holder.tvPrice.setText(item.price != null ? item.price : "تواصل للسعر");
        holder.tvSeller.setText("المعلن: " + (item.sellerName != null ? item.sellerName : "عضو Sudan Market"));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory, tvCity, tvTitle, tvPrice, tvSeller;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tvItemCategory);
            tvCity = itemView.findViewById(R.id.tvItemCity);
            tvTitle = itemView.findViewById(R.id.tvItemTitle);
            tvPrice = itemView.findViewById(R.id.tvItemPrice);
            tvSeller = itemView.findViewById(R.id.tvItemSeller);
        }
    }
}
