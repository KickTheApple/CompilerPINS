package pins25.phase;

import java.io.*;

import pins25.common.*;

/**
 * Leksikalni analizator.
 */
public class LexAn implements AutoCloseable {

	/** Izvorna datoteka. */
	private final Reader srcFile;

	/**
	 * Ustvari nov leksikalni analizator.
	 * 
	 * @param srcFileName Ime izvorne datoteke.
	 */
	public LexAn(final String srcFileName) {
		try {
			srcFile = new BufferedReader(new InputStreamReader(new FileInputStream(new File(srcFileName))));
			nextChar(); // Pripravi prvi znak izvorne datoteke (glej {@link nextChar}).
		} catch (FileNotFoundException __) {
			throw new Report.Error("Source file '" + srcFileName + "' not found.");
		}
	}

	@Override
	public void close() {
		try {
			srcFile.close();
		} catch (IOException __) {
			throw new Report.Error("Cannot close source file.");
		}
	}

	/** Trenutni znak izvorne datoteke (glej {@link nextChar}). */
	private int buffChar = -2;

	/** Vrstica trenutnega znaka izvorne datoteke (glej {@link nextChar}). */
	private int buffCharLine = 0;

	/** Stolpec trenutnega znaka izvorne datoteke (glej {@link nextChar}). */
	private int buffCharColumn = 0;

	/**
	 * Prebere naslednji znak izvorne datoteke.
	 * 
	 * Izvorno datoteko beremo znak po znak. Trenutni znak izvorne datoteke je
	 * shranjen v spremenljivki {@link buffChar}, vrstica in stolpec trenutnega
	 * znaka izvorne datoteke sta shranjena v spremenljivkah {@link buffCharLine} in
	 * {@link buffCharColumn}.
	 * 
	 * Zacetne vrednosti {@link buffChar}, {@link buffCharLine} in
	 * {@link buffCharColumn} so {@code '\n'}, {@code 0} in {@code 0}: branje prvega
	 * znaka izvorne datoteke bo na osnovi vrednosti {@code '\n'} spremenljivke
	 * {@link buffChar} prvemu znaku izvorne datoteke priredilo vrstico 1 in stolpec
	 * 1.
	 * 
	 * Pri branju izvorne datoteke se predpostavlja, da je v spremenljivki
	 * {@link buffChar} ves "cas veljaven znak. Zunaj metode {@link nextChar} so vse
	 * spremenljivke {@link buffChar}, {@link buffCharLine} in
	 * {@link buffCharColumn} namenjene le branju.
	 * 
	 * Vrednost {@code -1} v spremenljivki {@link buffChar} pomeni konec datoteke
	 * (vrednosti spremenljivk {@link buffCharLine} in {@link buffCharColumn} pa
	 * nista ve"c veljavni).
	 */
	private void nextChar() {
		try {
			switch (buffChar) {
			case -2: // Noben znak "se ni bil prebran.
				buffChar = srcFile.read();
				buffCharLine = buffChar == -1 ? 0 : 1;
				buffCharColumn = buffChar == -1 ? 0 : 1;
				return;
			case -1: // Konec datoteke je bil "ze viden.
				return;
			case '\n': // Prejsnji znak je koncal vrstico, zacne se nova vrstica.
				buffChar = srcFile.read();
				buffCharLine = buffChar == -1 ? buffCharLine : buffCharLine + 1;
				buffCharColumn = buffChar == -1 ? buffCharColumn : 1;
				return;
			case '\t': // Prejsnji znak je tabulator, ta znak je morda potisnjen v desno.
				buffChar = srcFile.read();
				while (buffCharColumn % 4 != 0)
					buffCharColumn += 1;
				buffCharColumn += 1;
				return;
			default: // Prejsnji znak je brez posebnosti.
				buffChar = srcFile.read();
				buffCharColumn += 1;
				return;
			}
		} catch (IOException __) {
			throw new Report.Error("Cannot read source file.");
		}
	}

	/**
	 * Trenutni leksikalni simbol.
	 * 
	 * "Ce vrednost spremenljivke {@code buffToken} ni {@code null}, je simbol "ze
	 * prebran iz vhodne datoteke, ni pa "se predan naprej sintaksnemu analizatorju.
	 * Ta simbol je dostopen z metodama {@link peekToken} in {@link takeToken}.
	 */
	private Token buffToken = null;

	/**
	 * Prebere naslednji leksikalni simbol, ki je nato dostopen preko metod
	 * {@link peekToken} in {@link takeToken}.
	 */
	private void nextToken() {

		String msg = "ERROR";
		StringBuilder lexikon = new StringBuilder();
		Token.Symbol smbol = null;

		int zacetekX = buffCharLine;
		int zacetekY = buffCharColumn;
		int konecX = buffCharLine;
		int konecY = buffCharColumn;

		boolean nasledNiredi = true;

		switch(buffChar) {

			case -1:
				smbol = Token.Symbol.EOF;
				zacetekX = 0;
				zacetekY = 0;
				konecX = 0;
				konecY = 0;
				nasledNiredi = false;
				break;

			case ' ':
				nextChar();
				nextToken();
				return;

			case '\r':
				nextChar();
				nextToken();
				return;

			case '\n':
				nextChar();
				nextToken();
				return;

			case '\t':
				nextChar();
				nextToken();
				return;

			case '\'':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '\\') {
					lexikon.append((char) buffChar);
					nextChar();
					if (buffChar == '\'' || buffChar == '\\' || buffChar == 'n') {
						lexikon.append((char) buffChar);
						nextChar();
					} else {
						for (int i = 0; i < 2; i++) {
							if (buffChar >= 48 && buffChar <= 57 || buffChar >= 97 && buffChar <= 102) {
								lexikon.append((char) buffChar);
								nextChar();
							} else {
								msg = "INVALID (char) SIGNALIZATION FORMAT";
								throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
							}
						}
					}
					if (buffChar == '\'') {
						lexikon.append((char) buffChar);
						smbol = Token.Symbol.CHARCONST;
						konecX = buffCharLine;
						konecY = buffCharColumn;
					} else {
						msg = "(char) DID NOT CONCLUDE WITH PROPER SYMBOL [ ' ]";
						throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
					}
				} else if (buffChar >= 32 && buffChar <= 126) {
					lexikon.append((char) buffChar);
					nextChar();
					if (buffChar == '\'') {
						lexikon.append((char) buffChar);
						smbol = Token.Symbol.CHARCONST;
						konecX = buffCharLine;
						konecY = buffCharColumn;
					} else {
						msg = "(char) DID NOT CONCLUDE WITH PROPER SYMBOL [ ' ]";
						throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
					}
				} else {
					msg = "INVALID (char) NOT IN RANGE [32 - 126]";
					throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
				}
				break;

			case '"':
				lexikon.append((char) buffChar);
				nextChar();
				while(buffChar >= 32 && buffChar <= 126) {
					if (buffChar == '\\') {
						lexikon.append((char) buffChar);
						nextChar();
						if (buffChar == '\"' || buffChar == '\\' || buffChar == 'n') {
							lexikon.append((char) buffChar);
							nextChar();
						} else {
							for (int i = 0; i < 2; i++) {
								if (buffChar >= 48 && buffChar <= 57 || buffChar >= 97 && buffChar <= 102) {
									lexikon.append((char) buffChar);
									nextChar();
								} else {
									msg = "INVALID (char) SIGNALIZATION FORMAT";
									throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
								}
							}
						}
					} else if (buffChar == '"') {
						lexikon.append((char) buffChar);
						konecX = buffCharLine;
						konecY = buffCharColumn;
						smbol = Token.Symbol.STRINGCONST;
						break;
					} else {
						lexikon.append((char) buffChar);
						nextChar();
					}
				}
				if (buffChar != '"') {
					// nasledNiredi = false;
					msg = "(string) DID NOT END WITH [ \" ]";
					throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
				}
				break;

			case '=':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '=') {
					lexikon.append((char) buffChar);
					smbol = Token.Symbol.EQU;
					konecX = buffCharLine;
					konecY = buffCharColumn;
				} else {
					smbol = Token.Symbol.ASSIGN;
					nasledNiredi = false;
				}
				break;

			case ',':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.COMMA;
				break;

			case '&':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '&') {
					lexikon.append((char) buffChar);
					smbol = Token.Symbol.AND;
					konecX = buffCharLine;
					konecY = buffCharColumn;
				} else {
					nasledNiredi = false;
					msg = "SINGLE [ & ] IS NOT ALLOWED";
					throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
				}
				break;

			case '|':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '|') {
					lexikon.append((char) buffChar);
					smbol = Token.Symbol.OR;
					konecX = buffCharLine;
					konecY = buffCharColumn;
				} else {
					nasledNiredi = false;
					msg = "SINGLE [ | ] IS NOT ALLOWED";
					throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
				}
				break;

			case '!':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '=') {
					lexikon.append((char) buffChar);
					smbol = Token.Symbol.NEQ;
					konecX = buffCharLine;
					konecY = buffCharColumn;
				} else {
					smbol = Token.Symbol.NOT;
					nasledNiredi = false;
				}
				break;

			case '>':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '=') {
					lexikon.append((char) buffChar);
					smbol = Token.Symbol.GEQ;
					konecX = buffCharLine;
					konecY = buffCharColumn;
				} else {
					smbol = Token.Symbol.GTH;
					nasledNiredi = false;
				}
				break;

			case '<':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '=') {
					lexikon.append((char) buffChar);
					smbol = Token.Symbol.LEQ;
					konecX = buffCharLine;
					konecY = buffCharColumn;
				} else {
					smbol = Token.Symbol.LTH;
					nasledNiredi = false;
				}
				break;

			case '+':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.ADD;
				break;

			case '-':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.SUB;
				break;

			case '*':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.MUL;
				break;

			case '/':
				lexikon.append((char) buffChar);
				nextChar();
				if (buffChar == '/') {
					while (buffChar != '\n' && buffChar != -1) {
						nextChar();
					}
					nextToken();
					return;
				} else {
					smbol = Token.Symbol.DIV;
					nasledNiredi = false;
				}
				break;

			case '%':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.MOD;
				break;

			case '^':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.PTR;
				break;

			case '(':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.LPAREN;
				break;

			case ')':
				lexikon.append((char) buffChar);
				smbol = Token.Symbol.RPAREN;
				break;

			default:

				if (buffChar >= 48 && buffChar <= 57) {
					lexikon.append((char) buffChar);
					nextChar();
					while (buffChar >= 48 && buffChar <= 57) {
						lexikon.append((char) buffChar);
						konecX = buffCharLine;
						konecY = buffCharColumn;
						nextChar();
					}
					nasledNiredi = false;
					smbol = Token.Symbol.INTCONST;
					if (lexikon.charAt(0) == '0' && lexikon.length() > 1) {
						msg = "(number) CANNOT HAVE LEADING [ 0 ] ZEROES";
						throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
					}
				} else if (buffChar >= 65 && buffChar <= 90 || buffChar >= 97 && buffChar <= 122 || buffChar == 95) {
					lexikon.append((char) buffChar);
					nextChar();
					while (buffChar >= 48 && buffChar <= 57 ||  buffChar >= 65 && buffChar <= 90 || buffChar >= 97 && buffChar <= 122 || buffChar == 95) {
						lexikon.append((char) buffChar);
						konecX = buffCharLine;
						konecY = buffCharColumn;
						nextChar();
					}
					nasledNiredi = false;
                    smbol = switch (lexikon.toString()) {
                        case "fun" -> Token.Symbol.FUN;
                        case "var" -> Token.Symbol.VAR;
                        case "if" -> Token.Symbol.IF;
                        case "then" -> Token.Symbol.THEN;
                        case "else" -> Token.Symbol.ELSE;
                        case "while" -> Token.Symbol.WHILE;
                        case "do" -> Token.Symbol.DO;
                        case "let" -> Token.Symbol.LET;
                        case "in" -> Token.Symbol.IN;
                        case "end" -> Token.Symbol.END;
                        default -> Token.Symbol.IDENTIFIER;
                    };
				} else {
					msg = String.format("INVALID SYMBOL [ %c ] DETECTED", (char) buffChar);
					throw new Report.Error(new Report.Location(zacetekX, zacetekY, konecX, konecY), msg);
				}
				break;

		}

		if (nasledNiredi) {
			nextChar();
		}

		buffToken = new Token(new Report.Location(zacetekX, zacetekY, konecX, konecY), smbol, lexikon.toString());


	    /*** TODO ***/

	}

	/**
	 * Vrne trenutni leksikalni simbol, ki ostane v lastnistvu leksikalnega
	 * analizatorja.
	 * 
	 * @return Leksikalni simbol.
	 */
	public Token peekToken() {
		if (buffToken == null)
			nextToken();
		return buffToken;
	}

	/**
	 * Vrne trenutni leksikalni simbol, ki preide v lastnistvo klicoce kode.
	 * 
	 * @return Leksikalni simbol.
	 */
	public Token takeToken() {
		if (buffToken == null)
			nextToken();
		final Token thisToken = buffToken;
		buffToken = null;
		return thisToken;
	}

	// --- ZAGON ---

	/**
	 * Zagon leksikalnega analizatorja kot samostojnega programa.
	 * 
	 * @param cmdLineArgs Argumenti v ukazni vrstici.
	 */
	public static void main(final String[] cmdLineArgs) {
		System.out.println("This is PINS'25 compiler (lexical analysis):");

		try {
			if (cmdLineArgs.length == 0)
				throw new Report.Error("No source file specified in the command line.");
			if (cmdLineArgs.length > 1)
				Report.warning("Unused arguments in the command line.");

			try (LexAn lexAn = new LexAn(cmdLineArgs[0])) {
				while (lexAn.peekToken().symbol() != Token.Symbol.EOF)
					System.out.println(lexAn.takeToken());
				System.out.println(lexAn.takeToken());
			}

			// Upajmo, da kdaj pridemo to te tocke.
			// A zavedajmo se sledecega:
			// 1. Prevod je zaradi napak v programu lahko napacen :-o
			// 2. Izvorni program se zdalec ni tisto, kar je programer hotel, da bi bil ;-)
			Report.info("Done.");
		} catch (Report.Error error) {
			// Izpis opisa napake.
			System.err.println(error.getMessage());
			System.exit(1);
		}
	}

}