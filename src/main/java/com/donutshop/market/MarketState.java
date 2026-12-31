package com.donutshop.market;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Auction house listings and buy orders, saved with the world. */
public class MarketState extends PersistentState {

	/** One /ah listing. */
	public static final class Auction {
		public final String id;
		public final String seller;
		public final String sellerName;
		public final ItemStack stack;
		public final long price; // cents, for the whole stack
		public final long time;

		public Auction(String id, String seller, String sellerName, ItemStack stack, long price, long time) {
			this.id = id;
			this.seller = seller;
			this.sellerName = sellerName;
			this.stack = stack;
			this.price = price;
			this.time = time;
		}
	}

	/** One /order buy order. Money for the unfilled part is held in escrow. */
	public static final class Order {
		public final String id;
		public final String owner;
		public final String ownerName;
		public final String item; // registry id
		public final Map<String, Integer> enchants;
		public int total;
		public int filled;
		public final long priceEach; // cents
		public final List<ItemStack> stash; // delivered items waiting for the owner
		public final long time;

		public Order(String id, String owner, String ownerName, String item, Map<String, Integer> enchants,
					 int total, int filled, long priceEach, List<ItemStack> stash, long time) {
			this.id = id;
			this.owner = owner;
			this.ownerName = ownerName;
			this.item = item;
			this.enchants = new LinkedHashMap<>(enchants);
			this.total = total;
			this.filled = filled;
			this.priceEach = priceEach;
			this.stash = new ArrayList<>(stash);
			this.time = time;
		}
	}

	private static final Codec<Auction> AUCTION_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("id").forGetter(a -> a.id),
			Codec.STRING.fieldOf("seller").forGetter(a -> a.seller),
			Codec.STRING.fieldOf("sellerName").forGetter(a -> a.sellerName),
			ItemStack.CODEC.fieldOf("item").forGetter(a -> a.stack),
			Codec.LONG.fieldOf("price").forGetter(a -> a.price),
			Codec.LONG.fieldOf("time").forGetter(a -> a.time)
	).apply(i, Auction::new));

	private static final Codec<Order> ORDER_CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("id").forGetter(o -> o.id),
			Codec.STRING.fieldOf("owner").forGetter(o -> o.owner),
			Codec.STRING.fieldOf("ownerName").forGetter(o -> o.ownerName),
			Codec.STRING.fieldOf("item").forGetter(o -> o.item),
			Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("enchants", Map.of()).forGetter(o -> o.enchants),
			Codec.INT.fieldOf("total").forGetter(o -> o.total),
			Codec.INT.fieldOf("filled").forGetter(o -> o.filled),
			Codec.LONG.fieldOf("priceEach").forGetter(o -> o.priceEach),
			ItemStack.CODEC.listOf().optionalFieldOf("stash", List.of()).forGetter(o -> o.stash),
			Codec.LONG.fieldOf("time").forGetter(o -> o.time)
	).apply(i, Order::new));

	public static final Codec<MarketState> CODEC = RecordCodecBuilder.create(i -> i.group(
			AUCTION_CODEC.listOf().optionalFieldOf("auctions", List.of()).forGetter(s -> s.auctions),
			ORDER_CODEC.listOf().optionalFieldOf("orders", List.of()).forGetter(s -> s.orders)
	).apply(i, MarketState::fromLists));

	// dataFixType = null: custom data, no vanilla data fixers.
	public static final PersistentStateType<MarketState> TYPE =
			new PersistentStateType<>("donutshop_market", () -> new MarketState(), CODEC, null);

	public final List<Auction> auctions = new ArrayList<>();
	public final List<Order> orders = new ArrayList<>();

	public MarketState() {}

	private static MarketState fromLists(List<Auction> auctions, List<Order> orders) {
		MarketState state = new MarketState();
		state.auctions.addAll(auctions);
		state.orders.addAll(orders);
		return state;
	}
}
