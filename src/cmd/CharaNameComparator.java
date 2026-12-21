package cmd;
//ANIMOLTO Junia: Character Name Comparator by ViveTheJoestar
import java.util.Comparator;

public class CharaNameComparator implements Comparator<CharaName> {
	@Override
	public int compare(CharaName n1, CharaName n2) {
		return n1.getName().compareTo(n2.getName());
	}
}