/*****************************************************************

*****************************************************************/

package museumVisit;

public class Paintings {	
	private int number;
	private String title;
	private String domain;

	public Paintings(int number, String title, String domain) {
		this.number = number;
		this.title = title;
		this.domain = domain;
	}

	public int getNumber() {
		return number;
	}

	public String getTitle() {
		return title;
	}

	public String getDomain() {
		return domain;
	}

	@Override
	public String toString() {
		return "Painting [number=" + number + ", title=" + title + ", domain=" + domain + "]";
	}
}