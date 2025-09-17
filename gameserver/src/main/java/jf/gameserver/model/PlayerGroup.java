package jf.gameserver.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.concurrent.CopyOnWriteArrayList;

import jf.commons.collections.EmptyIterator;
import jf.gameserver.network.l2.components.IStaticPacket;

/**
 * @author VISTALL
 * @date 14:03/22.06.2011
 */
public interface PlayerGroup extends Iterable<Player>
{
		
	public static final PlayerGroup EMPTY = new PlayerGroup()
	{
		@Override
		public void broadCast(IStaticPacket... packet)
		{

		}
		
		@Override
		public Stream<Player> stream()
		{
			return Stream.empty();
		}


		@Override
		public List<Player> getMembers(Player ... excluded)
		{
			return Collections.emptyList();
		}		
		
		@Override
		public Iterator<Player> iterator()
		{
			return EmptyIterator.getInstance();
		}
	};

	void broadCast(IStaticPacket... packet);
	List<Player> getMembers(Player ... excluded);	
	
	default Stream<Player> stream()
	{
		return getMembers().stream();
	}	
	
	default List<Player> getMembersInRange(GameObject obj, int range)
	{
		return stream().filter(member -> member.isInRangeZ(obj, range)).collect(Collectors.toList());
	}	
}
