package cmd;
//ANIMOLTO Junia by ViveTheJoestar
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Arrays;

public class Main {
	//NOTE: This method assumes that the CSV starts with a header and ends with a new line (or empty row). It will not work as intended otherwise.
	private static String[] getRows(File csv) throws IOException {
		int endOfHeader = 0, rowCnt = 0;
		RandomAccessFile raf = new RandomAccessFile(csv, "r");
		byte[] csvBytes = new byte[(int) raf.length()];
		raf.readFully(csvBytes);
		for (int pos = 0; pos < csvBytes.length; pos++) {
			if (csvBytes[pos] == 0x0A) {
				if (rowCnt == 0) endOfHeader = pos;
				rowCnt++;
			}
		}
		String[] rows = new String[rowCnt - 1];
		rowCnt = 0;
		int next = endOfHeader + 1, prev = endOfHeader + 1;
		for (int pos = endOfHeader + 1; pos < csvBytes.length; pos++) {
			if (csvBytes[pos] == 0x0A) {
				prev = next;
				next = pos;
				byte[] rowBytes = new byte[next - prev];
				next++;
				System.arraycopy(csvBytes, prev, rowBytes, 0, rowBytes.length);
				rows[rowCnt] = new String(rowBytes);
				rowCnt++;
			}
		}
		raf.close();
		return rows;
	}
	private static void writeBoneAndColData(CharaPak[] paks, File[] pakFiles, File dir, String[] rows) throws IOException {
		CharaName[] names = new CharaName[rows.length];
		for (int nameCnt = 0; nameCnt < names.length; nameCnt++) {
			int nameLen = rows[nameCnt].length();
			//Character names are assumed to be taken from Sparking Studio (formula: XYZ_NAME, where XYZ is a 3-digit number)
			names[nameCnt] = new CharaName(Integer.parseInt(rows[nameCnt].substring(0, 3)), rows[nameCnt].substring(4, nameLen - 1));
		}
		CharaNameComparator comp = new CharaNameComparator();
		//Sort character names by Character Reference order (aka by internal IDs, from Early Goku to SS1 Future Gohan)
		Arrays.sort(names, comp);
		File boneBinFile = dir.getParentFile().toPath().resolve("bone-data.bin").toFile();
		File colBinFile = dir.getParentFile().toPath().resolve("col-data.bin").toFile();;
		RandomAccessFile boneBin = new RandomAccessFile(boneBinFile, "rw");
		RandomAccessFile colBin = new RandomAccessFile(colBinFile, "rw");
		int[] boneIds = new int[68];
		for (int boneCnt = 0; boneCnt < boneIds.length; boneCnt++) boneIds[boneCnt] = boneCnt;
		//16 refers to the number of bytes per bone (3 coordinates = 12 bytes, plus an additional 4 from the bone ID)
		boneBin.write(new byte[16 * boneIds.length * names.length]);
		colBin.write(new byte[4 * names.length]);
		for (int pakCnt = 0; pakCnt < paks.length; pakCnt++) {
			if (paks[pakCnt].isValid()) {
				CharaName nameFromPak = new CharaName(-1, pakFiles[pakCnt].getName().replace("_1p.pak", ""));
				int charaIdx = Arrays.binarySearch(names, nameFromPak, comp);
				if (charaIdx >= 0) {
					int charaId = names[charaIdx].getId();
					int boneBinPos = 16 * boneIds.length * charaId, colBinPos = 4 * charaId; 
					boneBin.seek(boneBinPos);
					colBin.seek(colBinPos);
					System.out.println("Writing bone & coll. data for " + nameFromPak.getName() + " at " + boneBinPos + " (bone) & " + colBinPos + " (coll.)...");
					for (int boneCnt = 0; boneCnt < boneIds.length; boneCnt++) {
						boneBin.write(paks[charaIdx].getPositions(boneIds[boneCnt]));
						boneBin.write(ValueHandler.getValBytes(boneIds[boneCnt], paks[charaIdx].isInBigEndian()));
					}
					colBin.write(ValueHandler.getValBytes(paks[charaIdx].getCollisionX(), paks[charaIdx].isInBigEndian()));
				}
			}
		}
		boneBin.close();
		colBin.close();
	}
	public static void main(String[] args) throws IOException {
		String helpText = "USAGE: java -jar junia.jar \"path/to/folder/with/chara/paks\"";
		if (args.length > 0) {
			File folder = new File(args[0]);
			if (folder.isDirectory()) {
				//The CSV is assumed to be in the same directory as the folder containg the character PAKs
				File csv = folder.getParentFile().toPath().resolve("chara-names.csv").toFile();
				if (!csv.exists()) return;
				File[] pakFiles = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".pak"));
				CharaPak[] paks = new CharaPak[pakFiles.length];
				for (int pakCnt = 0; pakCnt < paks.length; pakCnt++)
					paks[pakCnt] = new CharaPak(pakFiles[pakCnt]);
				long start = System.currentTimeMillis();
				writeBoneAndColData(paks, pakFiles, folder, getRows(csv));
				long end = System.currentTimeMillis();
				System.out.println("TIME: " + (end - start) / 1000.0 + " s.");
			}
			else System.out.println(helpText);
		}
		else System.out.println(helpText);
	}
}