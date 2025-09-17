package jf.gameserver.skills.effects;

import jf.gameserver.model.Effect;
import jf.gameserver.model.Playable;
import jf.gameserver.stats.Env;
import jf.gameserver.utils.ItemFunctions;

/**
 * @author Anonymous 
 * @date 23:19:07 14 мая 2017 г.
 */

public class EffectRestoration extends Effect {
    private final int itemId;
    private final long count;

    public EffectRestoration(Env env, EffectTemplate template) {
        super(env, template);
        String item = getTemplate().getParam().getString("Item");
        itemId = Integer.parseInt(item.split(":")[0]);
        count = Long.parseLong(item.split(":")[1]);

    }

    @Override
    public void onStart() {
        super.onStart();
        ItemFunctions.addItem((Playable) getEffected(), itemId, count, true);
    }

    @Override
    protected boolean onActionTime() {
        return false;
    }
}
