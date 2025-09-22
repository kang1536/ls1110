package l2s.gameserver.model.actor.instances.player;

import java.util.HashMap;
import java.util.Map;

import l2s.gameserver.dao.CharacterMonsterBookDAO;
import l2s.gameserver.data.xml.holder.MonsterBookHolder;
import l2s.gameserver.model.Player;
import l2s.gameserver.network.l2.components.IBroadcastPacket;
import l2s.gameserver.network.l2.s2c.ExMonsterBook;
import l2s.gameserver.network.l2.s2c.ExMonsterBookCloseForce;
import l2s.gameserver.network.l2.s2c.ExMonsterBookRewardIcon;
import l2s.gameserver.templates.monsterbook.MonsterBookCard;
import l2s.gameserver.templates.monsterbook.MonsterBookReward;

public class MonsterBook
{
    private final Player owner;
    private final Map<Integer, CardProgress> progress = new HashMap<Integer, CardProgress>();
    
    public MonsterBook(Player owner) 
	{
        this.owner = owner;
    }
    
    public void restore() 
	{
        CharacterMonsterBookDAO.getInstance().restore(owner.getObjectId(), progress);
    }
    
    public int getKills(int cardId) 
	{
        final CardProgress cardProgress = progress.get(cardId);
        if (cardProgress == null) 
		{
            return 0;
        }
        return cardProgress.getKills();
    }
    
    public int getLevel(int cardId) 
	{
        final CardProgress cardProgress = progress.get(cardId);
        if (cardProgress == null) 
		{
            return 0;
        }
        return cardProgress.getLevel();
    }
    
    public void update(MonsterBookCard card) 
	{
        CardProgress cardProgress = progress.computeIfAbsent(card.getId(), c -> new CardProgress(card.getId(), 0, 0));
        if (cardProgress.getKills() < card.getMaxKills()) 
		{
            cardProgress.setKills(cardProgress.getKills() + 1);
            CharacterMonsterBookDAO.getInstance().replace(owner.getObjectId(), cardProgress);
            owner.sendPacket(ExMonsterBookCloseForce.STATIC);
            int rewardLevel = cardProgress.getLevel();
            if (cardProgress.getKills() >= card.getReward(rewardLevel).getKills() && rewardLevel <= card.getMaxLevel()) 
			{
                owner.sendPacket(ExMonsterBookRewardIcon.STATIC);
            }
        }
    }
    
    public void giveReward(int cardId) 
	{
        MonsterBookCard card = MonsterBookHolder.getInstance().getCardById(cardId);
        CardProgress cardProgress = progress.computeIfAbsent(cardId, c -> new CardProgress(cardId, 0, 0));
        MonsterBookReward reward = card.getReward(cardProgress.getLevel());
		
        if (cardProgress.getKills() >= reward.getKills() && cardProgress.getLevel() <= card.getMaxLevel()) 
		{
            cardProgress.setLevel(cardProgress.getLevel() + 1);
            CharacterMonsterBookDAO.getInstance().replace(owner.getObjectId(), cardProgress);
            owner.addExpAndSp(reward.getExp(), reward.getSp());
            owner.getFactionList().addProgress(card.getFaction(), reward.getPoints());
            owner.sendPacket(new ExMonsterBook(owner));
        }
    }
    
    @Override
    public String toString() 
	{
        return "MonsterBook[owner=" + this.owner.getName() + "]";
    }
    
    public static class CardProgress
    {
        private final int cardId;
        private int kills = 0;
        private int level = 0;
        
        public CardProgress(int cardId, int kills, int level) 
		{
            this.cardId = cardId;
            this.kills = kills;
            this.level = level;
        }
        
        public int getCardId() 
		{
            return cardId;
        }
        
        public int getKills() 
		{
            return kills;
        }
        
        public void setKills(int kills) 
		{
            this.kills = kills;
        }
        
        public int getLevel() 
		{
            return level;
        }
        
        public void setLevel(int level) 
		{
            this.level = level;
        }
    }
}
