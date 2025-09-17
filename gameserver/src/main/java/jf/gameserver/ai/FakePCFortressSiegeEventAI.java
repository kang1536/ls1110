package jf.gameserver.ai;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jf.commons.util.Rnd;
import jf.gameserver.data.BuffereReaderFile;
import jf.gameserver.geodata.GeoEngine;
import jf.gameserver.listener.actor.OnDeathListener;
import jf.gameserver.model.Creature;
import jf.gameserver.model.GameObject;
import jf.gameserver.model.Player;
import jf.gameserver.model.Skill;
import jf.gameserver.model.World;
import jf.gameserver.model.Zone;
import jf.gameserver.model.entity.events.impl.FortressSiegeEvent;
import jf.gameserver.model.entity.events.impl.SiegeEvent;
import jf.gameserver.model.instances.DoorInstance;
import jf.gameserver.model.instances.NpcInstance;
import jf.gameserver.model.items.ItemInstance;
import jf.gameserver.model.pledge.Clan;
import jf.gameserver.model.pledge.UnitMember;
import jf.gameserver.network.l2.components.SystemMsg;
import jf.gameserver.tables.SkillTable;
import jf.gameserver.templates.fakeplayer.FakePlayerAITemplate;
import jf.gameserver.utils.FakePlayerUtils;
import jf.gameserver.utils.ItemFunctions;
import jf.gameserver.utils.Location;
import jf.gameserver.utils.TradeHelper;

public class FakePCFortressSiegeEventAI extends FakeAI implements OnDeathListener {
    public static final String ATTACKERS = "attackers";
    public static final String DEFENDERS = "defenders";
    private final Player player = getActor();
    private final Clan _clan;
    private int _fortress_id;
    private List<Location> locations = new ArrayList<>();
    private boolean _read_attack = false;
    private int _radius;
    private int _height;
    private Creature _target;
    private int _moving_Attempts;
    private boolean _isInFlag;
    private Player _this_take_the_flag;
    private long _useSkillTime;
    private ItemInstance _oldFlag;

    public FakePCFortressSiegeEventAI(Player player, FakePlayerAITemplate aiTemplate) throws IOException {
        super(player, aiTemplate);
        _clan = player.getClan();
    }

    public boolean start() {
        if (!isValidPlayer()) {
            return false;
        }
        adjustPlayerState();

        if (player.is_fortress() == 0) {
            return true;
        }
        if (player.is_fortress() != 1) {
            return false;
        }
        if (player.isAlikeDead()) {
            isDeath();
        }
        if (_isInFlag && !player.isAlikeDead()) {
            useFlagSkill();
            nextPoint();
            return true;
        }
        if (_this_take_the_flag != null) {
            Creature target = getTargetToAttack();
            if (target != null) {
                attack(target);
            } else {
                player.getAI().setIntention(CtrlIntention.AI_INTENTION_FOLLOW, _this_take_the_flag, 100);
            }
            return true;
        }
        isAttacked();
        return true;
    }

    private boolean isValidPlayer() {
        return player.isInZone(Zone.ZoneType.SIEGE) &&
                player.getLevel() >= 40 &&
                player.is_fortress() != -1 &&
                player.isFakePlayer();
    }

    private void adjustPlayerState() {
        if (player.isMounted()) {
            player.setMount(0, 0, 0);
        }
        if (player.getTransformation() != 0) {
            player.setTransformation(0);
        }
        if (player.isInStoreMode()) {
            TradeHelper.addPartyStopPSS(player);
        }
        if (player.isSitting()) {
            player.standUp();
        }
    }

    private Creature getTargetToAttack() {
        GameObject object = _this_take_the_flag.getTarget();
        Creature target = object instanceof Creature ? (Creature) object : null;
        if (target != null && !target.isAlikeDead()) {
            return target;
        }
        if (_target != null && !_target.isAlikeDead()) {
            return _target;
        }
        return getChar(player, 500, 20);
    }

    private void isDeath() {
        if (player.getClan().getEventMember() == player) {
            System.out.println(player.getName() + "死亡");
            _useSkillTime = System.currentTimeMillis() * 2L;
        }
    }

    private void isAttacked() {
        if (!_read_attack) {
            attackOrDefense(player);
            read_attack_defenders("data\\fake_players\\fortressattackers");
            _radius = 200;
            _height = 20;
            player.teleToLocation(locations.get(0));
            _read_attack = true;
        }
        attackAI();
    }

    public void attackAI() {
        UnitMember leader = player.getClan().getLeader();
        if (leader != null && leader.isOnline()) {
            GameObject leaderTarget = leader.getPlayer().getTarget();
            if (leaderTarget instanceof Creature && leaderTarget.isDoor() && !((Creature) leaderTarget).isAlikeDead()) {
                player.setTarget(leaderTarget);
                attack((Creature) leaderTarget);
                return;
            }
        }
        if (_target != null && !_target.isAlikeDead()) {
            player.setTarget(_target);
            if (!_target.isDoor() || _target.isAlikeDead()) {
                attack(_target);
                return;
            }
            Location loc = getDoorLoc((DoorInstance) _target);
            int range = getAttackRange();
            if (!player.isInRange(loc, range) && !player.isMoving) {
                player.moveToLocation(loc, 0, true);
                player.setTarget(_target);
                return;
            }
            attack(_target);
        } else {
            Creature target = getChar(player, _radius, _height);
            if (target != null) {
                _target = target;
                return;
            }
            nextPoint();
        }
    }

    private int getAttackRange() {
        return player.isMageClass() ? Rnd.get(50, 150) : player.getPhysicalAttackRange();
    }

    private boolean read_attack_defenders(String castlePath) {
        List<String> filePaths = new ArrayList<>();
        File castle = new File(castlePath);
        if (!castle.isDirectory()) {
            return true;
        }
        File[] listOfFiles = castle.listFiles();
        if (listOfFiles != null) {
            for (File file : listOfFiles) {
                if (file.isFile() && file.getName().startsWith(String.valueOf(_fortress_id))) {
                    filePaths.add(castlePath + "\\" + file.getName());
                }
            }
            if (!filePaths.isEmpty()) {
                locations = BuffereReaderFile.findLocations(Rnd.get(filePaths));
                return false;
            }
        }
        return true;
    }

    public Creature getChar(Player activeChar, int radius, int height) {
        Creature nearest_target = null;
        List<Creature> creatures = getCreaturesInRange(activeChar, radius, height);
        for (Creature creature : creatures) {
            if (nearest_target == null || player.getDistance3D(creature) < player.getDistance3D(nearest_target)) {
                nearest_target = creature;
            }
        }
        if (nearest_target != null && player.getTarget() != nearest_target) {
            return nearest_target;
        }
        return null;
    }

    protected List<Creature> getCreaturesInRange(Player activeChar, int radius, int height) {
        List<Creature> creatures = new ArrayList<>();
        for (Creature cha : World.getAroundCharacters(activeChar, radius, height)) {
            if (checkForAttack(cha)) {
                creatures.add(cha);
            }
        }
        return creatures;
    }

    public boolean checkForAttack(Creature target) {
        return !target.isAlikeDead() &&
                !target.isPeaceNpc() &&
                !target.isInvul() &&
                GeoEngine.canSeeTarget(player, target, false) &&
                (!target.isServitor() || isValidServitorTarget(target));
    }

    private boolean isValidServitorTarget(Creature target) {
        Player owner = target.getPlayer();
        return owner.getClan() != player.getClan() &&
                owner.getParty() != player.getClan().getLeader().getPlayer().getParty();
    }

    public boolean checkIfInZone(Creature target) {
        return target.getZone(Zone.ZoneType.SIEGE) == player.getZone(Zone.ZoneType.SIEGE);
    }

    private Location getDoorLoc(DoorInstance door) {
        return GeoEngine.moveCheckForAI(player.getLoc(), door.getLoc(), player.getGeoIndex());
    }

    public int attackOrDefense(Player activeChar) {
        SiegeEvent<?, ?> _siegeEvent = activeChar.getEvent(FortressSiegeEvent.class);
        if (_siegeEvent != null) {
            if (_siegeEvent.getSiegeClan(DEFENDERS, activeChar.getClan()) != null) {
                _fortress_id = _siegeEvent.getId();
                return 0;
            } else if (_siegeEvent.getSiegeClan(ATTACKERS, activeChar.getClan()) != null) {
                _fortress_id = _siegeEvent.getId();
                return 1;
            }
        }
        return -1;
    }

    private void recallNPC(Player activeChar) {
        GameObject obj = activeChar.getTarget();
        if (obj != null && obj.isNpc()) {
            obj.setLoc(activeChar.getLoc());
            ((NpcInstance) obj).broadcastCharInfo();
        }
    }

    public boolean doorIsAttackable(DoorInstance door) {
        return !(door.isOpen() || door.isInvul());
    }

    private void lootFlag() {
        if (_isInFlag) {
            return;
        }
        for (GameObject object : World.getAroundObjects(player, 300, 200)) {
            if (object instanceof ItemInstance) {
                ItemInstance item = (ItemInstance) object;
                if (!item.getName().contains("斗争旗")) {
                    continue;
                }
                if (!GeoEngine.canMoveToCoord(player.getX(), player.getY(), player.getZ(), item.getX(), item.getY(), item.getZ(), player.getGeoIndex())) {
                    continue;
                }
                if (!player.isMoving) {
                    player.moveToLocation(item.getLoc(), 0, true);
                }
                item.onAction(player, false);
                player.setTarget(null);
                ItemInstance item_7 = player.getInventory().getPaperdollItem(7);
                _isInFlag = item_7 != null && item_7.getName().contains("斗争旗");
                break;
            }
        }
    }

    private boolean flagInHand() {
        if (_isInFlag) {
            _this_take_the_flag = null;
            player.setFollowTarget(null);
            return true;
        }
        for (Creature creature : player.getAroundCharacters(1000, 100)) {
            if (creature != null && creature.isPlayer() && creature.getPlayer() != player) {
                Player target = creature.getPlayer();
                ItemInstance item_7 = target.getInventory().getPaperdollItem(7);
                boolean flag = item_7 != null && item_7.getName().contains("斗争旗");
                if (flag && target.getClan() == player.getClan()) {
                    _this_take_the_flag = target;
                    return true;
                }
            }
        }
        return false;
    }

    private void nextPoint() 
	{
        if (locations.isEmpty()) 
		{
          return;
        }
        Location loc = locations.get(0);
        if (!player.isMoving) 
		{
            player.moveToLocation(loc, 0, true);
            _moving_Attempts++;
            if (_moving_Attempts > 80) 
		    {
                player.teleToLocation(loc);
                _moving_Attempts = 0;
            }
            setDefaultRadiusAndHeight();
        }
        if (player.isInRange(loc, 5L)) 
		{
            int index = locations.indexOf(loc);
            if (index != -1) 
			{
                locations.remove(index);
                _moving_Attempts = 0;
            }
            Clan clan = player.getClan();
            if (clan.getEventMember() == player && !_isInFlag) 
			{
                lootFlag();
            }
            if (!_isInFlag && _this_take_the_flag == null) 
		 	{
                flagInHand();
            }
            setDefaultRadiusAndHeight();
        }
        if (locations.size() == 1)
		{
            locations.clear();
            FortressSiegeEvent siegeEvent = player.getEvent(FortressSiegeEvent.class);
            broadcastMessages(siegeEvent);
        }
    }

    private void setDefaultRadiusAndHeight() 
    {
        _radius = 200;
        _height = 20;
    }

    private void broadcastMessages(FortressSiegeEvent siegeEvent) 
	{
        siegeEvent.broadcastTo(SystemMsg.THE_OPPOSING_CLAN_HAS_STARTED_TO_ENGRAVE_THE_HOLY_ARTIFACT, new String[]{ATTACKERS});
        siegeEvent.broadcastTo(SystemMsg.THE_OPPOSING_CLAN_HAS_STARTED_TO_ENGRAVE_THE_HOLY_ARTIFACT, new String[]{DEFENDERS});
    }

    private void hoistFlag() 
	{
        long currentTime = System.currentTimeMillis();
        if (_useSkillTime != 0 && _useSkillTime + 180000 < currentTime) 
		{
            player.abortCast(true, false);
            player.abortAttack(true, false);
            FakePlayerUtils.checkInventory(this);
            FortressSiegeEvent siegeEvent = player.getEvent(FortressSiegeEvent.class);
            siegeEvent.processStep(_clan);
            player.set_fortress(-1);
        }
    }

    public void transposing(int itemId) 
    {
        ItemInstance FlagItem = ItemFunctions.createItem(itemId);
        _oldFlag = player.getInventory().getPaperdollItem(7);
        FlagItem.setCustomType1(77);
        player.getInventory().addItem(FlagItem);
        player.getInventory().equipItem(FlagItem);
        player.sendChanges();
    }

    public void transposingBack(ItemInstance item) 
	{
        player.getInventory().equipItem(item);
        player.sendChanges();
    }

    public void useFlagSkill() 
	{
        if (locations.isEmpty()) 
	    {
            if (!player.isCastingNow()) 
	    	{
                transposing(9819);
                Skill skill = SkillTable.getInstance().getInfo(10161, 1);
                Cast(skill, player);
                _useSkillTime = System.currentTimeMillis();
            } 
	    	else 
	     	{
                hoistFlag();
            }
        }
    }
}