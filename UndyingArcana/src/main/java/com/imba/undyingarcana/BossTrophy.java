package com.imba.undyingarcana;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 13 Collectible 3D Boss Trophy Pedestals (one for every BossBestiary entry).
 * Placed in a home or Clan Fortress, each trophy hovers its Boss sigil in 3D and emits a
 * 16-block Sanctuary Aura buff tailored to that Boss!
 */
@Mod.EventBusSubscriber(modid = "undyingarcana")
public class BossTrophy extends Block {
    private static final AxisAlignedBB AABB = new AxisAlignedBB(0.125, 0.0, 0.125, 0.875, 0.875, 0.875);

    public BossTrophy() {
        super(Material.ROCK);
        this.setHardness(3.5f);
        this.setResistance(60.0f);
        this.setLightLevel(0.75f);
        this.setHarvestLevel("pickaxe", 1);
    }

    public static ItemStack stackOf(String bossId) {
        ItemStack st = new ItemStack(ModItems.BOSS_TROPHY);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("ua_trophy_boss", bossId == null || bossId.isEmpty() ? "undying_king" : bossId);
        st.setTagCompound(tag);
        return st;
    }

    public static String bossOf(ItemStack st) {
        if (st == null || st.isEmpty() || !st.hasTagCompound()) return "undying_king";
        String id = st.getTagCompound().getString("ua_trophy_boss");
        return id.isEmpty() ? "undying_king" : id;
    }

    public static String auraLabel(String bossId) {
        if (bossId == null) return "Regeneration I";
        switch (bossId) {
            case "plague_mother": return "Regeneration I & Poison Ward";
            case "bone_colossus": return "Resistance I";
            case "frost_lich": return "Resistance I & +4 Mana/3s";
            case "mirror_lich": return "Night Vision & +6 Mana/3s";
            case "crimson_matriarch": return "Strength I";
            case "infernal_brute": return "Fire Resistance & Strength I";
            case "gale_sovereign": return "Speed I & Jump Boost I";
            case "thunder_warden": return "Haste I & Speed I";
            case "fallen_seraph": return "Regeneration I & Absorption I";
            case "void_stalker": return "Speed I & Night Vision";
            case "undying_king": return "Strength I & Resistance I";
            case "astral_calamity": return "Haste I, Strength I & +10 Mana/3s";
            default: return "Haste I";
        }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new Tile();
    }

    @Override
    public void onBlockPlacedBy(World w, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        TileEntity te = w.getTileEntity(pos);
        if (te instanceof Tile) {
            ((Tile) te).setBossId(bossOf(stack));
        }
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        // Handled in harvestBlock so TileEntity NBT is preserved
    }

    @Override
    public void harvestBlock(World w, EntityPlayer player, BlockPos pos, IBlockState state, @Nullable TileEntity te, ItemStack stack) {
        String id = te instanceof Tile ? ((Tile) te).bossId : "undying_king";
        if (!w.isRemote) {
            spawnAsEntity(w, pos, stackOf(id));
        }
    }

    @Override
    public boolean onBlockActivated(World w, BlockPos pos, IBlockState state, EntityPlayer p, EnumHand hand, EnumFacing side, float hx, float hy, float hz) {
        if (hand != EnumHand.MAIN_HAND) return false;
        if (!w.isRemote) {
            TileEntity te = w.getTileEntity(pos);
            String id = te instanceof Tile ? ((Tile) te).bossId : "undying_king";
            BossBestiary.Entry e = BossBestiary.byId(id);
            String name = e != null ? e.name : id;
            Fx.sound(p, ModSounds.id("obelisk_chime"), 0.7f, 1.25f);
            p.sendStatusMessage(new TextComponentString("\u00a76\u2726 Trophy of " + name + " \u00a77— Sanctuary Aura (16b): \u00a7b" + auraLabel(id)), true);
        }
        return true;
    }

    @SubscribeEvent
    public static void onBossDrops(LivingDropsEvent e) {
        EntityLivingBase dead = e.getEntityLiving();
        if (dead == null || dead.world.isRemote || !Stats.on(dead.world)) return;
        String bossId = null;
        if (dead instanceof EntityLSBoss && !((EntityLSBoss) dead).isLesser()) {
            bossId = ((EntityLSBoss) dead).bossId();
        } else if (dead instanceof EntityZombieWarlord || dead.getTags().contains("ua_warlord")) {
            bossId = "zombie_warlord";
        }
        if (bossId == null) return;
        // 30% chance to drop Boss Trophy + 30% chance to drop an Arcane Enchanted Book!
        if (dead.world.rand.nextFloat() < 0.30f) {
            e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.6, dead.posZ, stackOf(bossId)));
        }
        if (dead.world.rand.nextFloat() < 0.30f) {
            e.getDrops().add(new EntityItem(dead.world, dead.posX, dead.posY + 0.6, dead.posZ, ArcaneEnchants.randomBook(dead.world.rand)));
        }
    }

    public static final class ItemTrophy extends ItemBlock {
        public ItemTrophy(Block b) {
            super(b);
            this.setMaxStackSize(16);
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            String id = bossOf(stack);
            BossBestiary.Entry e = BossBestiary.byId(id);
            return "\u00a76\u2726 Trophy: " + (e != null ? e.name : id);
        }

        @Override
        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (this.isInCreativeTab(tab)) {
                for (BossBestiary.Entry e : BossBestiary.ALL) {
                    items.add(stackOf(e.id));
                }
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, @Nullable World w, List<String> tip, ITooltipFlag flag) {
            String id = bossOf(s);
            BossBestiary.Entry e = BossBestiary.byId(id);
            tip.add("\u00a7e3D Boss Trophy Pedestal" + (e != null ? " \u00a77(" + e.tier + ")" : ""));
            tip.add("\u00a7bBase Aura (16 blocks): \u00a7f" + auraLabel(id));
            tip.add("\u00a78Place in your home or Clan Fortress to empower allies.");
        }
    }

    public static final class Tile extends TileEntity implements ITickable {
        public String bossId = "undying_king";
        private int tick;

        public void setBossId(String id) {
            this.bossId = (id == null || id.isEmpty()) ? "undying_king" : id;
            this.markDirty();
            if (this.world != null && !this.world.isRemote) {
                IBlockState st = this.world.getBlockState(this.pos);
                this.world.notifyBlockUpdate(this.pos, st, st, 3);
            }
        }

        @Override
        public void update() {
            if (this.world == null || this.world.isRemote) return;
            if (++this.tick % 60 != 0) return;
            AxisAlignedBB box = new AxisAlignedBB(this.pos).grow(16.0);
            List<EntityPlayer> players = this.world.getEntitiesWithinAABB(EntityPlayer.class, box);
            if (players.isEmpty()) return;
            for (EntityPlayer p : players) {
                applyAura(p, this.bossId);
            }
            if (this.tick % 180 == 0) {
                BossBestiary.Entry e = BossBestiary.byId(this.bossId);
                int el = e != null ? e.element : Fx.HOLY;
                Fx.send(this.world, Fx.v(6, 1), el, this.pos.getX() + 0.5, this.pos.getY() + 1.0, this.pos.getZ() + 0.5, 0.0, 0.0, 0.0, 0.9, 0.0, 8, -1);
            }
        }

        private static void applyAura(EntityPlayer p, String id) {
            switch (id) {
                case "plague_mother":
                    keep(p, MobEffects.REGENERATION, 0);
                    p.removePotionEffect(MobEffects.POISON);
                    break;
                case "bone_colossus":
                    keep(p, MobEffects.RESISTANCE, 0);
                    break;
                case "frost_lich":
                    keep(p, MobEffects.RESISTANCE, 0);
                    Power.addMana(p, 4.0f);
                    break;
                case "mirror_lich":
                    keep(p, MobEffects.NIGHT_VISION, 0);
                    Power.addMana(p, 6.0f);
                    break;
                case "crimson_matriarch":
                    keep(p, MobEffects.STRENGTH, 0);
                    break;
                case "infernal_brute":
                    keep(p, MobEffects.FIRE_RESISTANCE, 0);
                    keep(p, MobEffects.STRENGTH, 0);
                    break;
                case "gale_sovereign":
                    keep(p, MobEffects.SPEED, 0);
                    keep(p, MobEffects.JUMP_BOOST, 0);
                    break;
                case "thunder_warden":
                    keep(p, MobEffects.HASTE, 0);
                    keep(p, MobEffects.SPEED, 0);
                    break;
                case "fallen_seraph":
                    keep(p, MobEffects.REGENERATION, 0);
                    keep(p, MobEffects.ABSORPTION, 0);
                    break;
                case "void_stalker":
                    keep(p, MobEffects.SPEED, 0);
                    keep(p, MobEffects.NIGHT_VISION, 0);
                    break;
                case "undying_king":
                    keep(p, MobEffects.STRENGTH, 0);
                    keep(p, MobEffects.RESISTANCE, 0);
                    break;
                case "astral_calamity":
                    keep(p, MobEffects.HASTE, 0);
                    keep(p, MobEffects.STRENGTH, 0);
                    Power.addMana(p, 10.0f);
                    break;
                default:
                    keep(p, MobEffects.HASTE, 0);
                    break;
            }
        }

        private static void keep(EntityPlayer p, Potion pot, int amp) {
            PotionEffect cur = p.getActivePotionEffect(pot);
            if (cur == null || cur.getDuration() < 120) {
                p.addPotionEffect(new PotionEffect(pot, 240, amp, true, false));
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setString("ua_boss", this.bossId);
            return tag;
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            if (tag.hasKey("ua_boss")) {
                this.bossId = tag.getString("ua_boss");
            }
        }

        @Override
        public NBTTagCompound getUpdateTag() {
            return this.writeToNBT(new NBTTagCompound());
        }

        @Nullable
        @Override
        public SPacketUpdateTileEntity getUpdatePacket() {
            return new SPacketUpdateTileEntity(this.pos, 1, this.getUpdateTag());
        }

        @Override
        public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
            this.readFromNBT(pkt.getNbtCompound());
        }
    }
}
