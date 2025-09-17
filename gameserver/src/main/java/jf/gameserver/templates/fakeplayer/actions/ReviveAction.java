package jf.gameserver.templates.fakeplayer.actions;

import jf.gameserver.ai.FakeAI;
import jf.gameserver.model.Player;
import jf.gameserver.model.base.RestartType;
import jf.gameserver.network.l2.c2s.RequestRestartPoint;

/**
 * @author Bonux
**/
public class ReviveAction extends AbstractAction
{
	public ReviveAction()
	{
		super(100.);
	}

	@Override
	public boolean performAction(FakeAI ai)
	{
		Player player = ai.getActor();
		if(player.isDead())
			RequestRestartPoint.requestRestart(player, RestartType.TO_VILLAGE);
		return true;
	}
}