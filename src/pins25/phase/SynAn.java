package pins25.phase;

import java.lang.reflect.Array;
import java.util.*;

import pins25.common.*;

/**
 * Sintaksni analizator.
 */
public class SynAn implements AutoCloseable {

	/** Leksikalni analizator. */
	private final LexAn lexAn;
	private HashMap<AST.Node, Report.Locatable> attrLoc;
	private Token beginToken;
	private Token finalToken;

	/**
	 * Ustvari nov sintaksni analizator.
	 *
	 * @param srcFileName Ime izvorne datoteke.
	 */
	public SynAn(final String srcFileName) {
		this.lexAn = new LexAn(srcFileName);
	}

	@Override
	public void close() {
		lexAn.close();
	}

	/**
	 * Prevzame leksikalni analizator od leksikalnega analizatorja in preveri, ali
	 * je prave vrste.
	 *
	 * @param symbol Pricakovana vrsta leksikalnega simbola.
	 * @return Prevzeti leksikalni simbol.
	 */
	private Token check(Token.Symbol symbol) {
		final Token token = lexAn.takeToken();
		if (token.symbol() != symbol)
			throw new Report.Error(token, "Unexpected symbol '" + token.lexeme() + "'.");
		return token;
	}

	/**
	 * Opravi sintaksno analizo.
	 */
	public AST.Node parse(HashMap<AST.Node, Report.Locatable> attrLoc) {
		this.attrLoc = attrLoc;
		final AST.Nodes<AST.MainDef> defs = parseProgram();
		if (lexAn.peekToken().symbol() != Token.Symbol.EOF)
			Report.warning(lexAn.peekToken(),
					"Unexpected text '" + lexAn.peekToken().lexeme() + "...' at the end of the program.");
		return defs;
	}

	AST.Nodes<AST.MainDef> parseProgram() {
		ArrayList<AST.MainDef> mainDefs = new ArrayList<>();
		mainDefs.add(parseDefinitions());
		mainDefs.addAll(parseProgram1());
		return new AST.Nodes<>(mainDefs);
	}

	ArrayList<AST.MainDef> parseProgram1() {
		ArrayList<AST.MainDef> mainDefs = new ArrayList<>();
		if (lexAn.peekToken().symbol() != Token.Symbol.EOF) {
			mainDefs.add(parseDefinitions());
			mainDefs.addAll(parseProgram1());
		}
		return mainDefs;
	}

	AST.MainDef parseDefinitions() {
		Token identifier;
		Token fun;
		Token var;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.FUN:
				fun = check(Token.Symbol.FUN);
				identifier = check(Token.Symbol.IDENTIFIER);
				return parseDefinitions1(fun, identifier);
			case Token.Symbol.VAR:
				var = check(Token.Symbol.VAR);
				identifier = check(Token.Symbol.IDENTIFIER);
				return parseDefinitions2(var, identifier);
			default:
				throw new Report.Error("NEITHER [ fun ] or [ var ]");
		}
	}

	AST.MainDef parseDefinitions1(Token fun, Token identifer) {
		Token lparToken = check(Token.Symbol.LPAREN);
		ArrayList<AST.ParDef> parDefs = parseParameters();
		Token rparToken = check(Token.Symbol.RPAREN);
		finalToken = rparToken;
		return parseDefinitions11(fun, identifer, parDefs);
	}


	AST.MainDef parseDefinitions11(Token fun, Token identifer, ArrayList<AST.ParDef> parDefs) {
		Token assignToken;
		ArrayList<AST.Stmt> stmts = new ArrayList<>();
		AST.FunDef funDef;
		if (lexAn.peekToken().symbol() == Token.Symbol.ASSIGN) {
			assignToken = check(Token.Symbol.ASSIGN);
			stmts = parseStatements();
		}
		funDef = new AST.FunDef(identifer.lexeme(), parDefs, stmts);
		attrLoc.put(funDef, new Report.Location(fun, finalToken));
		return funDef;
	}

	AST.MainDef parseDefinitions2(Token var, Token identifier) {
		Token assing = check(Token.Symbol.ASSIGN);
		finalToken = assing;
		ArrayList<AST.Init> inits = parseInitializers();
		AST.VarDef varDef = new AST.VarDef(identifier.lexeme(), inits);
		attrLoc.put(varDef, new Report.Location(var, finalToken));
		return varDef;
	}

	ArrayList<AST.ParDef> parseParameters() {
		ArrayList<AST.ParDef> parDefs = new ArrayList<>();
		if (lexAn.peekToken().symbol() == Token.Symbol.IDENTIFIER) {
			Token identifier = check(Token.Symbol.IDENTIFIER);
			finalToken = identifier;
			AST.ParDef pDef = new AST.ParDef(identifier.lexeme());
			attrLoc.put(pDef, new Report.Location(identifier, finalToken));
			parDefs.add(pDef);
			parDefs.addAll(parseParameters1());
		}
		return parDefs;
	}

	ArrayList<AST.ParDef> parseParameters1() {
		ArrayList<AST.ParDef> parDefs = new ArrayList<>();
		if (lexAn.peekToken().symbol() == Token.Symbol.COMMA) {
			check(Token.Symbol.COMMA);
			Token identifier = check(Token.Symbol.IDENTIFIER);
			finalToken = identifier;
			AST.ParDef pDef = new AST.ParDef(identifier.lexeme());
			attrLoc.put(pDef, new Report.Location(identifier, finalToken));
			parDefs.add(pDef);
			parDefs.addAll(parseParameters1());
		}
		return parDefs;
	}

	ArrayList<AST.Init> parseInitializers() {
		ArrayList<AST.Init> inits = new ArrayList<>();
		if (lexAn.peekToken().symbol() == Token.Symbol.INTCONST || lexAn.peekToken().symbol() == Token.Symbol.CHARCONST || lexAn.peekToken().symbol() == Token.Symbol.STRINGCONST) {
			inits.add(parseInitializer());
			inits.addAll(parseInitializers1());
		}
		return inits;
	}

	ArrayList<AST.Init> parseInitializers1() {
		ArrayList<AST.Init> inits = new ArrayList<>();
		if (lexAn.peekToken().symbol() == Token.Symbol.COMMA) {
			check(Token.Symbol.COMMA);
			inits.add(parseInitializer());
			inits.addAll(parseInitializers1());
		}
		return inits;
	}

	AST.Init parseInitializer() {
		Token constatine;
		AST.AtomExpr.Type type;
		AST.AtomExpr atomExpr;
		AST.AtomExpr holder;
		AST.Init initizer;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.INTCONST:
				constatine = check(Token.Symbol.INTCONST);
				finalToken = constatine;
				type = AST.AtomExpr.Type.INTCONST;
				atomExpr = new AST.AtomExpr(type, constatine.lexeme());
				initizer = parseInitializer1(atomExpr, constatine);
				attrLoc.put(initizer, new Report.Location(constatine, finalToken));
				return initizer;
			case Token.Symbol.CHARCONST:
				constatine = check(Token.Symbol.CHARCONST);
				finalToken = constatine;
				type = AST.AtomExpr.Type.CHRCONST;
				atomExpr = new AST.AtomExpr(type, constatine.lexeme());
				holder = new AST.AtomExpr(AST.AtomExpr.Type.INTCONST, "1");
				attrLoc.put(atomExpr, constatine);
				initizer = new AST.Init(holder, atomExpr);
				attrLoc.put(initizer, new Report.Location(constatine, finalToken));
				return initizer;
			case Token.Symbol.STRINGCONST:
				constatine = check(Token.Symbol.STRINGCONST);
				finalToken = constatine;
				type = AST.AtomExpr.Type.STRCONST;
				atomExpr = new AST.AtomExpr(type, constatine.lexeme());
				holder = new AST.AtomExpr(AST.AtomExpr.Type.INTCONST, "1");
				attrLoc.put(atomExpr, constatine);
				initizer = new AST.Init(holder, atomExpr);
				attrLoc.put(initizer, new Report.Location(constatine, finalToken));
				return initizer;
			default:
				throw new Report.Error("TOKEN IS NOT [ const ]");
		}
	}

	AST.Init parseInitializer1(AST.AtomExpr atomExpr, Token constatin) {
		if (lexAn.peekToken().symbol() == Token.Symbol.MUL) {
			check(Token.Symbol.MUL);
			AST.AtomExpr postAtom = parseConst();
			attrLoc.put(postAtom, new Report.Location(finalToken, finalToken));
			return new AST.Init(atomExpr, postAtom);
		} else {
			AST.AtomExpr holder = new AST.AtomExpr(AST.AtomExpr.Type.INTCONST, "1");
			attrLoc.put(atomExpr, new Report.Location(constatin, finalToken));
			return new AST.Init(holder, atomExpr);
		}
	}

	AST.AtomExpr parseConst() {
		Token atomToken;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.INTCONST:
				atomToken = check(Token.Symbol.INTCONST);
				finalToken = atomToken;
				return new AST.AtomExpr(AST.AtomExpr.Type.INTCONST, atomToken.lexeme());
			case Token.Symbol.CHARCONST:
				atomToken = check(Token.Symbol.CHARCONST);
				finalToken = atomToken;
				return new AST.AtomExpr(AST.AtomExpr.Type.CHRCONST, atomToken.lexeme());
			case Token.Symbol.STRINGCONST:
				atomToken = check(Token.Symbol.STRINGCONST);
				finalToken = atomToken;
				return new AST.AtomExpr(AST.AtomExpr.Type.STRCONST, atomToken.lexeme());
			default:
				throw new Report.Error("TOKEN IS NOT [ const ]");
		}
	}

	ArrayList<AST.Stmt> parseStatements() {
		ArrayList<AST.Stmt> stmts = new ArrayList<>();
		stmts.add(parseStatement());
		stmts.addAll(parseStatements1());
		return stmts;
	}

	ArrayList<AST.Stmt> parseStatements1() {
		ArrayList<AST.Stmt> stmts = new ArrayList<>();
		if (lexAn.peekToken().symbol() == Token.Symbol.COMMA) {
			check(Token.Symbol.COMMA);
			stmts.add(parseStatement());
			stmts.addAll(parseStatements1());
		}
		return stmts;
	}

	AST.Stmt parseStatement() {
		Token ifToken;
		Token whileToken;
		Token doToken;
		Token thenToken;
		Token letToken;
		Token inToken;
		Token endToken;

		Token firstToken;
		AST.Expr condExpr;
		ArrayList<AST.Stmt> stmts1;
		ArrayList<AST.Stmt> stmts2;
		ArrayList<AST.MainDef> subMainDef;

		AST.Stmt finalStatement;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.IF:
				ifToken = check(Token.Symbol.IF);
				condExpr = parseExpression();
				thenToken = check(Token.Symbol.THEN);
				stmts1 = parseStatements();
				stmts2 = parseStatement2();
				endToken = check(Token.Symbol.END);
				finalToken = endToken;
				finalStatement = new AST.IfStmt(condExpr, stmts1, stmts2);
				attrLoc.put(finalStatement, new Report.Location(ifToken, finalToken));
				return finalStatement;
			case Token.Symbol.WHILE:
				whileToken = check(Token.Symbol.WHILE);
				condExpr = parseExpression();
				doToken = check(Token.Symbol.DO);
				stmts1 = parseStatements();
				endToken = check(Token.Symbol.END);
				finalToken = endToken;
				finalStatement = new AST.WhileStmt(condExpr, stmts1);
				attrLoc.put(finalStatement, new Report.Location(whileToken, finalToken));
				return finalStatement;
			case Token.Symbol.LET:
				letToken = check(Token.Symbol.LET);
				subMainDef = parseSubDefinition();
				inToken = check(Token.Symbol.IN);
				stmts1 = parseStatements();
				endToken = check(Token.Symbol.END);
				finalToken = endToken;
				finalStatement = new AST.LetStmt(subMainDef, stmts1);
				attrLoc.put(finalStatement, new Report.Location(letToken, finalToken));
				return finalStatement;
			default:
				firstToken = lexAn.peekToken();
				condExpr = parseExpression();
				finalStatement = parseStatement1(condExpr);
				attrLoc.put(finalStatement, new Report.Location(firstToken, finalToken));
				return finalStatement;
		}
	}

	AST.Stmt parseStatement1(AST.Expr condExpr) {
		Token assignToken;
		AST.Expr exprSecond;
		if (lexAn.peekToken().symbol() == Token.Symbol.ASSIGN) {
			assignToken = check(Token.Symbol.ASSIGN);
			exprSecond = parseExpression();
			return new AST.AssignStmt(condExpr, exprSecond);
		} else {
			return new AST.ExprStmt(condExpr);
		}
	}

	ArrayList<AST.Stmt> parseStatement2() {
		ArrayList<AST.Stmt> elseStmts = new ArrayList<>();
		if (lexAn.peekToken().symbol() == Token.Symbol.ELSE) {
			check(Token.Symbol.ELSE);
			elseStmts = parseStatements();
		}
		return elseStmts;
	}

	ArrayList<AST.MainDef> parseSubDefinition() {
		ArrayList<AST.MainDef> subMainDefs = new ArrayList<>();
		subMainDefs.add(parseDefinitions());
		subMainDefs.addAll(parseSubDefinition1());
		return subMainDefs;
	}

	ArrayList<AST.MainDef> parseSubDefinition1() {
		ArrayList<AST.MainDef> subMainDefs = new ArrayList<>();
		if (lexAn.peekToken().symbol() != Token.Symbol.IN) {
			subMainDefs.add(parseDefinitions());
			subMainDefs.addAll(parseSubDefinition1());
		}
		return subMainDefs;
	}

	AST.Expr parseExpression() {
		AST.Expr orExpr;
		Token firstToken = lexAn.peekToken();
		orExpr = parseExpression1();
		orExpr = parseExpression_1(orExpr, firstToken);
		return orExpr;
	}

	AST.Expr parseExpression_1(AST.Expr orExpr, Token firstToken) {
		Token orToken;
		AST.Expr exprSecond;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.OR:
				orToken = check(Token.Symbol.OR);
				exprSecond = parseExpression1();
				orExpr = new AST.BinExpr(AST.BinExpr.Oper.OR, orExpr, exprSecond);
				attrLoc.put(orExpr, new Report.Location(firstToken, finalToken));
				orExpr = parseExpression_1(orExpr, firstToken);
				return orExpr;
			default:
				return orExpr;
		}
	}

	AST.Expr parseExpression1() {
		AST.Expr andExpr;
		Token firstToken = lexAn.peekToken();
		andExpr = parseExpression2();
		andExpr = parseExpression1_1(andExpr, firstToken);
		return andExpr;
	}

	AST.Expr parseExpression1_1(AST.Expr andExpr, Token firstToken) {
		Token andToken;
		AST.Expr exprSecond;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.AND:
				andToken =check(Token.Symbol.AND);
				exprSecond = parseExpression2();
				andExpr = new AST.BinExpr(AST.BinExpr.Oper.AND, andExpr, exprSecond);
				attrLoc.put(andExpr, new Report.Location(firstToken, finalToken));
				andExpr = parseExpression1_1(andExpr, firstToken);
				return andExpr;
			default:
				return andExpr;
		}
	}

	AST.Expr parseExpression2() {
		AST.Expr equalExpr;
		Token firstToken = lexAn.peekToken();
		equalExpr = parseExpression3();
		equalExpr = parseExpression2_1(equalExpr, firstToken);
		return equalExpr;
	}

	AST.Expr parseExpression2_1(AST.Expr equalExpr, Token firstToken) {
		Token equToken;
		Token neqToken;
		Token lthToken;
		Token gthToken;
		Token leqToken;
		Token geqToken;
		AST.Expr secondExpr;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.EQU:
				equToken = check(Token.Symbol.EQU);
				secondExpr = parseExpression3();
				equalExpr = new AST.BinExpr(AST.BinExpr.Oper.EQU, equalExpr, secondExpr);
				attrLoc.put(equalExpr, new Report.Location(firstToken, finalToken));
				return equalExpr;
			case Token.Symbol.NEQ:
				neqToken = check(Token.Symbol.NEQ);
				secondExpr = parseExpression3();
				equalExpr = new AST.BinExpr(AST.BinExpr.Oper.NEQ, equalExpr, secondExpr);
				attrLoc.put(equalExpr, new Report.Location(firstToken, finalToken));
				return equalExpr;
			case Token.Symbol.LTH:
				lthToken = check(Token.Symbol.LTH);
				secondExpr = parseExpression3();
				equalExpr = new AST.BinExpr(AST.BinExpr.Oper.LTH, equalExpr, secondExpr);
				attrLoc.put(equalExpr, new Report.Location(firstToken, finalToken));
				return equalExpr;
			case Token.Symbol.GTH:
				gthToken = check(Token.Symbol.GTH);
				secondExpr = parseExpression3();
				equalExpr = new AST.BinExpr(AST.BinExpr.Oper.GTH, equalExpr, secondExpr);
				attrLoc.put(equalExpr, new Report.Location(firstToken, finalToken));
				return equalExpr;
			case Token.Symbol.LEQ:
				leqToken = check(Token.Symbol.LEQ);
				secondExpr = parseExpression3();
				equalExpr = new AST.BinExpr(AST.BinExpr.Oper.LEQ, equalExpr, secondExpr);
				attrLoc.put(equalExpr, new Report.Location(firstToken, finalToken));
				return equalExpr;
			case Token.Symbol.GEQ:
				geqToken = check(Token.Symbol.GEQ);
				secondExpr = parseExpression3();
				equalExpr = new AST.BinExpr(AST.BinExpr.Oper.GEQ, equalExpr, secondExpr);
				attrLoc.put(equalExpr, new Report.Location(firstToken, finalToken));
				return equalExpr;
			default:
				return equalExpr;
		}
	}

	AST.Expr parseExpression3() {
		AST.Expr addSubExpr;
		Token firstToken = lexAn.peekToken();
		addSubExpr = parseExpression4();
		addSubExpr = parseExpression3_1(addSubExpr, firstToken);
		return addSubExpr;
	}

	AST.Expr parseExpression3_1(AST.Expr addSubExpr, Token firstToken) {
		Token addToken;
		Token subToken;
		AST.Expr exprSecond;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.ADD:
				addToken = check(Token.Symbol.ADD);
				exprSecond = parseExpression4();
				addSubExpr = new AST.BinExpr(AST.BinExpr.Oper.ADD, addSubExpr, exprSecond);
				attrLoc.put(addSubExpr, new Report.Location(firstToken, finalToken));
				addSubExpr = parseExpression3_1(addSubExpr, firstToken);
				return addSubExpr;
			case Token.Symbol.SUB:
				subToken = check(Token.Symbol.SUB);
				exprSecond = parseExpression4();
				addSubExpr = new AST.BinExpr(AST.BinExpr.Oper.SUB, addSubExpr, exprSecond);
				attrLoc.put(addSubExpr, new Report.Location(firstToken, finalToken));
				addSubExpr = parseExpression3_1(addSubExpr, firstToken);
				return addSubExpr;
			default:
				return addSubExpr;
		}
	}

	AST.Expr parseExpression4() {
		AST.Expr exprMulDiv;
		Token firstToken = lexAn.peekToken();
		exprMulDiv = parseExpression5();
		exprMulDiv = parseExpression4_1(exprMulDiv, firstToken);
		return exprMulDiv;
	}

	AST.Expr parseExpression4_1(AST.Expr exprMulDiv, Token firstToken) {
		Token mulToken;
		Token divToken;
		Token modToken;
		AST.Expr exprSecond;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.MUL:
				mulToken = check(Token.Symbol.MUL);
				exprSecond = parseExpression5();
				exprMulDiv = new AST.BinExpr(AST.BinExpr.Oper.MUL, exprMulDiv, exprSecond);
				attrLoc.put(exprMulDiv, new Report.Location(firstToken, finalToken));
				exprMulDiv = parseExpression4_1(exprMulDiv, firstToken);
				return exprMulDiv;
			case Token.Symbol.DIV:
				divToken = check(Token.Symbol.DIV);
				exprSecond = parseExpression5();
				exprMulDiv = new AST.BinExpr(AST.BinExpr.Oper.DIV, exprMulDiv, exprSecond);
				attrLoc.put(exprMulDiv, new Report.Location(firstToken, finalToken));
				exprMulDiv = parseExpression4_1(exprMulDiv, firstToken);
				return exprMulDiv;
			case Token.Symbol.MOD:
				modToken = check(Token.Symbol.MOD);
				exprSecond = parseExpression5();
				exprMulDiv = new AST.BinExpr(AST.BinExpr.Oper.MOD, exprMulDiv, exprSecond);
				attrLoc.put(exprMulDiv, new Report.Location(firstToken, finalToken));
				exprMulDiv = parseExpression4_1(exprMulDiv, firstToken);
				return exprMulDiv;
			default:
				return exprMulDiv;
		}
	}

	AST.Expr parseExpression5() {
		Token notToken;
		Token addToken;
		Token subToken;
		Token ptrToken;

		AST.Expr preExpr;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.NOT:
				notToken = check(Token.Symbol.NOT);
				preExpr = new AST.UnExpr(AST.UnExpr.Oper.NOT, parseExpression5());
				attrLoc.put(preExpr, new Report.Location(notToken, finalToken));
				return preExpr;
			case Token.Symbol.ADD:
				addToken = check(Token.Symbol.ADD);
				preExpr = new AST.UnExpr(AST.UnExpr.Oper.ADD, parseExpression5());
				attrLoc.put(preExpr, new Report.Location(addToken, finalToken));
				return preExpr;
			case Token.Symbol.SUB:
				subToken = check(Token.Symbol.SUB);
				preExpr = new AST.UnExpr(AST.UnExpr.Oper.SUB, parseExpression5());
				attrLoc.put(preExpr, new Report.Location(subToken, finalToken));
				return preExpr;
			case Token.Symbol.PTR:
				ptrToken = check(Token.Symbol.PTR);
				preExpr = new AST.UnExpr(AST.UnExpr.Oper.MEMADDR, parseExpression5());
				attrLoc.put(preExpr, new Report.Location(ptrToken, finalToken));
				return preExpr;
			default:
				return parseExpression6();
		}
	}

	AST.Expr parseExpression6() {
		AST.Expr finExpr;
		Token firstToken = lexAn.peekToken();
		finExpr = parseExpressionFinish();
		finExpr = parseExpression6_1(finExpr, firstToken);
		return finExpr;
	}

	AST.Expr parseExpression6_1(AST.Expr finExpr, Token firstToken) {
        if (lexAn.peekToken().symbol() == Token.Symbol.PTR) {
            Token ptr = check(Token.Symbol.PTR);
			finalToken = ptr;
			finExpr = new AST.UnExpr(AST.UnExpr.Oper.VALUEAT, finExpr);
			attrLoc.put(finExpr, new Report.Location(firstToken, finalToken));
            finExpr = parseExpression6_1(finExpr, firstToken);
        }
		return finExpr;
	}

	AST.Expr parseExpressionFinish() {
		Token intconstToken;
		Token charconstToken;
		Token stringconstToken;
		Token identifierToken;
		Token lparenToken;
		Token rparenToken;

		AST.Expr finExpr;
		switch (lexAn.peekToken().symbol()) {
			case Token.Symbol.INTCONST:
				intconstToken = check(Token.Symbol.INTCONST);
				finalToken = intconstToken;
				finExpr = new AST.AtomExpr(AST.AtomExpr.Type.INTCONST, intconstToken.lexeme());
				attrLoc.put(finExpr, new Report.Location(intconstToken, finalToken));
				return finExpr;
			case Token.Symbol.CHARCONST:
				charconstToken = check(Token.Symbol.CHARCONST);
				finalToken = charconstToken;
				finExpr = new AST.AtomExpr(AST.AtomExpr.Type.CHRCONST, charconstToken.lexeme());
				attrLoc.put(finExpr, new Report.Location(charconstToken, finalToken));
				return finExpr;
			case Token.Symbol.STRINGCONST:
				stringconstToken = check(Token.Symbol.STRINGCONST);
				finalToken = stringconstToken;
				finExpr = new AST.AtomExpr(AST.AtomExpr.Type.STRCONST, stringconstToken.lexeme());
				attrLoc.put(finExpr, new Report.Location(stringconstToken, finalToken));
				return finExpr;
			case Token.Symbol.IDENTIFIER:
				identifierToken = check(Token.Symbol.IDENTIFIER);
				finalToken = identifierToken;
				finExpr = parseExpressionArguments(identifierToken);
				return finExpr;
			case Token.Symbol.LPAREN:
				lparenToken = check(Token.Symbol.LPAREN);
				AST.Expr expr = parseExpression();
				rparenToken = check(Token.Symbol.RPAREN);
				finalToken = rparenToken;
				attrLoc.put(expr, new Report.Location(lparenToken, finalToken));
				return expr;
			default:
				throw new Report.Error(lexAn.peekToken().location() + " NI VALIDEN EXPRESSION SIMBOL");
		}
	}

	AST.Expr parseExpressionArguments(Token identifier) {
		Token lparenToken;
		Token rparenToken;
		AST.Expr idenExpr;
		if (lexAn.peekToken().symbol() == Token.Symbol.LPAREN) {
			lparenToken = check(Token.Symbol.LPAREN);
			ArrayList<AST.Expr> exprArgs = parseArguments();
			rparenToken = check(Token.Symbol.RPAREN);
			finalToken = rparenToken;
			idenExpr = new AST.CallExpr(identifier.lexeme(), exprArgs);
			attrLoc.put(idenExpr, new Report.Location(identifier, finalToken));
			return idenExpr;
		} else {
			idenExpr = new AST.VarExpr(identifier.lexeme());
			attrLoc.put(idenExpr, new Report.Location(identifier, finalToken));
			return idenExpr;
		}
	}

	ArrayList<AST.Expr> parseArguments() {
		ArrayList<AST.Expr> exprArgs = new ArrayList<>();
		if (lexAn.peekToken().symbol() != Token.Symbol.RPAREN) {
			exprArgs.add(parseExpression());
			exprArgs.addAll(parseArguments1());
		}
		return exprArgs;
	}

	ArrayList<AST.Expr> parseArguments1() {
		ArrayList<AST.Expr> exprArgs = new ArrayList<>();
		if (lexAn.peekToken().symbol() == Token.Symbol.COMMA) {
			check(Token.Symbol.COMMA);
			exprArgs.add(parseExpression());
			exprArgs.addAll(parseArguments1());
		}
		return exprArgs;
	}


	/*** TODO ***/

	// --- ZAGON ---

	/**
	 * Zagon sintaksnega analizatorja kot samostojnega programa.
	 *
	 * @param cmdLineArgs Argumenti v ukazni vrstici.
	 */
	public static void main(final String[] cmdLineArgs) {
		System.out.println("This is PINS'25 compiler (syntax analysis):");

		try {
			if (cmdLineArgs.length == 0)
				throw new Report.Error("No source file specified in the command line.");
			if (cmdLineArgs.length > 1)
				Report.warning("Unused arguments in the command line.");

			try (SynAn synAn = new SynAn(cmdLineArgs[0])) {
				synAn.parse(new HashMap<AST.Node, Report.Locatable>());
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

// Report.info(lexAn.peekToken().symbol().toString() + " - " + lexAn.peekToken().lexeme());
