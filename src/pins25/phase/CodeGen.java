package pins25.phase;

import java.util.*;

import pins25.common.*;

/**
 * Generiranje kode.
 */
public class CodeGen {

	@SuppressWarnings({ "doclint:missing" })
	public CodeGen() {
		throw new Report.InternalError();
	}

	/**
	 * Abstraktno sintaksno drevo z dodanimi atributi izracuna pomnilniske
	 * predstavitve.
	 * 
	 * Atributi:
	 * <ol>
	 * <li>({@link Abstr}) lokacija kode, ki pripada posameznemu vozliscu;</li>
	 * <li>({@link SemAn}) definicija uporabljenega imena;</li>
	 * <li>({@link SemAn}) ali je dani izraz levi izraz;</li>
	 * <li>({@link Memory}) klicni zapis funkcije;</li>
	 * <li>({@link Memory}) dostop do parametra;</li>
	 * <li>({@link Memory}) dostop do spremenljivke;</li>
	 * <li>({@link CodeGen}) seznam ukazov, ki predstavljajo kodo programa;</li>
	 * <li>({@link CodeGen}) seznam ukazov, ki predstavljajo podatke programa.</li>
	 * </ol>
	 */
	public static class AttrAST extends Memory.AttrAST {

		/** Atribut: seznam ukazov, ki predstavljajo kodo programa. */
		public final Map<AST.Node, List<PDM.CodeInstr>> attrCode;

		/** Atribut: seznam ukazov, ki predstavljajo podatke programa. */
		public final Map<AST.Node, List<PDM.DataInstr>> attrData;

		/**
		 * Ustvari novo abstraktno sintaksno drevo z dodanimi atributi generiranja kode.
		 * 
		 * @param attrAST  Abstraktno sintaksno drevo z dodanimi atributi pomnilniske
		 *                 predstavitve.
		 * @param attrCode Attribut: seznam ukazov, ki predstavljajo kodo programa.
		 * @param attrData Attribut: seznam ukazov, ki predstavljajo podatke programa.
		 */
		public AttrAST(final Memory.AttrAST attrAST, final Map<AST.Node, List<PDM.CodeInstr>> attrCode,
				final Map<AST.Node, List<PDM.DataInstr>> attrData) {
			super(attrAST);
			this.attrCode = attrCode;
			this.attrData = attrData;
		}

		/**
		 * Ustvari novo abstraktno sintaksno drevo z dodanimi atributi generiranja kode.
		 * 
		 * @param attrAST Abstraktno sintaksno drevo z dodanimi atributi generiranja
		 *                kode.
		 */
		public AttrAST(final AttrAST attrAST) {
			super(attrAST);
			this.attrCode = attrAST.attrCode;
			this.attrData = attrAST.attrData;
		}

		@Override
		public String head(final AST.Node node, final boolean highlighted) {
			final StringBuffer head = new StringBuffer();
			head.append(super.head(node, false));
			return head.toString();
		}

		@Override
		public void desc(final int indent, final AST.Node node, final boolean highlighted) {
			super.desc(indent, node, false);
			System.out.print(highlighted ? "\033[31m" : "");
			if (attrCode.get(node) != null) {
				List<PDM.CodeInstr> instrs = attrCode.get(node);
				if (instrs != null) {
					if (indent > 0)
						System.out.printf("%" + indent + "c", ' ');
					System.out.printf("--- Code: ---\n");
					for (final PDM.CodeInstr instr : instrs) {
						if (indent > 0)
							System.out.printf("%" + indent + "c", ' ');
						System.out.println((instr instanceof PDM.LABEL ? "" : "  ") + instr.toString());
					}
				}
			}
			if (attrData.get(node) != null) {
				List<PDM.DataInstr> instrs = attrData.get(node);
				if (instrs != null) {
					if (indent > 0)
						System.out.printf("%" + indent + "c", ' ');
					System.out.printf("--- Data: ---\n");
					for (final PDM.DataInstr instr : instrs) {
						if (indent > 0)
							System.out.printf("%" + indent + "c", ' ');
						System.out.println((instr instanceof PDM.LABEL ? "" : "  ") + instr.toString());
					}
				}
			}
			System.out.print(highlighted ? "\033[30m" : "");
			return;
		}

	}

	/**
	 * Izracuna kodo programa
	 * 
	 * @param memoryAttrAST Abstraktno sintaksno drevo z dodanimi atributi izracuna
	 *                      pomnilniske predstavitve.
	 * @return Abstraktno sintaksno drevo z dodanimi atributi izracuna pomnilniske
	 *         predstavitve.
	 */
	public static AttrAST generate(final Memory.AttrAST memoryAttrAST) {
		AttrAST attrAST = new AttrAST(memoryAttrAST, new HashMap<AST.Node, List<PDM.CodeInstr>>(),
				new HashMap<AST.Node, List<PDM.DataInstr>>());
		(new CodeGenerator(attrAST)).generate();
		return attrAST;
	}

	/**
	 * Generiranje kode v abstraktnem sintaksnem drevesu.
	 */
	private static class CodeGenerator {

		/**
		 * Abstraktno sintaksno drevo z dodanimi atributi izracuna pomnilniske
		 * predstavitve.
		 */
		private final AttrAST attrAST;

		/** Stevec anonimnih label. */
		private int labelCounter = 0;

		/**
		 * Ustvari nov generator kode v abstraktnem sintaksnem drevesu.
		 * 
		 * @param attrAST Abstraktno sintaksno drevo z dodanimi atributi izracuna
		 *                pomnilniske predstavitve.
		 */
		public CodeGenerator(final AttrAST attrAST) {
			this.attrAST = attrAST;
		}

		/**
		 * Sprozi generiranje kode v abstraktnem sintaksnem drevesu.
		 * 
		 * @return Abstraktno sintaksno drevo z dodanimi atributi izracuna pomnilniske
		 *         predstavitve.
		 */
		public AttrAST generate() {
			attrAST.ast.accept(new Generator(), null);
			return new AttrAST(attrAST, Collections.unmodifiableMap(attrAST.attrCode),
					Collections.unmodifiableMap(attrAST.attrData));
		}

		/** Obiskovalec, ki generira kodo v abstraktnem sintaksnem drevesu. */
		private class Generator implements AST.FullVisitor<List<PDM.CodeInstr>, Mem.Frame> {

			@SuppressWarnings({ "doclint:missing" })
			public Generator() {
			}

			// TODO: REMOVE 0 AT END OF MY STRINGSthi

			@Override
			public List<PDM.CodeInstr> visit(AST.VarDef varDef, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				ArrayList<PDM.DataInstr> podatage = new ArrayList<>();

				List<AST.Init> allInits = varDef.inits.getAll();

				podatage.add(new PDM.LABEL(varDef.name+"init", attrAST.attrLoc.get(varDef)));
				podatage.add(new PDM.DATA(allInits.size(), attrAST.attrLoc.get(varDef)));

				for (AST.Init init : allInits) {
					podatage.add(new PDM.DATA(Integer.parseInt(init.num.value), attrAST.attrLoc.get(varDef)));
					if (init.value.type == AST.AtomExpr.Type.INTCONST) {
						podatage.add(new PDM.DATA(1, attrAST.attrLoc.get(varDef)));
						podatage.add(new PDM.DATA(Integer.parseInt(init.value.value), attrAST.attrLoc.get(varDef)));
					} else if (init.value.type == AST.AtomExpr.Type.CHRCONST) {
						podatage.add(new PDM.DATA(1, attrAST.attrLoc.get(varDef)));
						podatage.add(new PDM.DATA((int) init.value.value.charAt(1), attrAST.attrLoc.get(varDef)));
					} else {
						Vector<Integer> stringDecoded = Memory.decodeStrConst(init.value, attrAST.attrLoc.get(varDef));
						podatage.add(new PDM.DATA(stringDecoded.size(), attrAST.attrLoc.get(varDef)));
						for (int i = 0; i < stringDecoded.size(); i++) {
							podatage.add(new PDM.DATA(stringDecoded.get(i), attrAST.attrLoc.get(varDef)));
						}
					}
				}

				Mem.Access varAcces = attrAST.attrVarAccess.get(varDef);
				if (varAcces instanceof Mem.AbsAccess) {

					podatage.add(new PDM.LABEL(varDef.name, attrAST.attrLoc.get(varDef)));
					podatage.add(new PDM.SIZE(varAcces.size, attrAST.attrLoc.get(varDef)));
					attrAST.attrData.put(varDef, podatage);

					instructions.add(new PDM.NAME(varDef.name, attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.NAME(varDef.name+"init", attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.INIT(attrAST.attrLoc.get(varDef)));
					attrAST.attrCode.put(varDef, instructions);

				} else if (varAcces instanceof Mem.RelAccess) {

					attrAST.attrData.put(varDef, podatage);

					instructions.add(new PDM.PUSH(-varAcces.size, attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.POPN(attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.REGN(PDM.REGN.Reg.FP, attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.PUSH(((Mem.RelAccess) varAcces).offset, attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.OPER(PDM.OPER.Oper.ADD, attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.NAME(varDef.name+"init", attrAST.attrLoc.get(varDef)));
					instructions.add(new PDM.INIT(attrAST.attrLoc.get(varDef)));

					attrAST.attrCode.put(varDef, instructions);

				} else {}

				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.Init init, Mem.Frame arg) {
				init.num.accept(this, arg);
				init.value.accept(this, arg);
				return null;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.FunDef funDef, Mem.Frame arg) {
				if (funDef.stmts.size() == 0) {
					return null;
				}

				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				instructions.add(new PDM.LABEL(funDef.name, attrAST.attrLoc.get(funDef)));

				List<AST.ParDef> allPars = funDef.pars.getAll();
				for (AST.ParDef par : allPars) {
					instructions.addAll(par.accept(this, attrAST.attrFrame.get(funDef)));
				}

				List<AST.Stmt> allStmts = funDef.stmts.getAll();
				for (AST.Stmt stmt : allStmts) {
					instructions.addAll(stmt.accept(this, attrAST.attrFrame.get(funDef)));
				}
				instructions.add(new PDM.PUSH(allPars.size() * 4, attrAST.attrLoc.get(funDef)));
				instructions.add(new PDM.RETN(attrAST.attrFrame.get(funDef), attrAST.attrLoc.get(funDef)));
                attrAST.attrCode.put(funDef, instructions);
				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.ParDef parDef, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.WhileStmt whileStmt, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();

				int label1 = labelCounter++;
				int label2 = labelCounter++;
				int label3 = labelCounter++;

				instructions.add(new PDM.LABEL(String.valueOf(label3), attrAST.attrLoc.get(whileStmt)));

				instructions.addAll(whileStmt.cond.accept(this, arg));
				instructions.add(new PDM.NAME(String.valueOf(label1), attrAST.attrLoc.get(whileStmt)));
				instructions.add(new PDM.NAME(String.valueOf(label2), attrAST.attrLoc.get(whileStmt)));
				instructions.add(new PDM.CJMP(attrAST.attrLoc.get(whileStmt)));


				instructions.add(new PDM.LABEL(String.valueOf(label1), attrAST.attrLoc.get(whileStmt)));
				List<AST.Stmt> allStmts = whileStmt.stmts.getAll();
				for (AST.Stmt stmt : allStmts) {
					instructions.addAll(stmt.accept(this, arg));
				}
				instructions.add(new PDM.NAME(String.valueOf(label3), attrAST.attrLoc.get(whileStmt)));
				instructions.add(new PDM.UJMP(attrAST.attrLoc.get(whileStmt)));
				instructions.add(new PDM.LABEL(String.valueOf(label2), attrAST.attrLoc.get(whileStmt)));

				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.LetStmt letStmt, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				List<AST.MainDef> allDefs = letStmt.defs.getAll();
				for (AST.MainDef def : allDefs) {
					if (def instanceof AST.VarDef) {
						instructions.addAll(def.accept(this, arg));
					} else {
						def.accept(this, arg);
					}
				}

				List<AST.Stmt> allStmts = letStmt.stmts.getAll();
				for (AST.Stmt stmt : allStmts) {
					instructions.addAll(stmt.accept(this, arg));
				}
				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.IfStmt ifStmt, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				instructions.addAll(ifStmt.cond.accept(this, arg));

				int label1 = labelCounter++;
				int label2 = labelCounter++;
				int label3 = labelCounter++;
				instructions.add(new PDM.NAME(String.valueOf(label1), attrAST.attrLoc.get(ifStmt)));
				instructions.add(new PDM.NAME(String.valueOf(label2), attrAST.attrLoc.get(ifStmt)));
				instructions.add(new PDM.CJMP(attrAST.attrLoc.get(ifStmt)));

				List<AST.Stmt> thenStmts = ifStmt.thenStmts.getAll();
				List<AST.Stmt> elseStmts = ifStmt.elseStmts.getAll();
				if (elseStmts.isEmpty()) {
					instructions.add(new PDM.LABEL(String.valueOf(label1), attrAST.attrLoc.get(ifStmt)));
					for (AST.Stmt thenStmt : thenStmts) {
						instructions.addAll(thenStmt.accept(this, arg));
					}
					instructions.add(new PDM.LABEL(String.valueOf(label2), attrAST.attrLoc.get(ifStmt)));
				} else {
					instructions.add(new PDM.LABEL(String.valueOf(label1), attrAST.attrLoc.get(ifStmt)));
					for (AST.Stmt thenStmt : thenStmts) {
						instructions.addAll(thenStmt.accept(this, arg));
					}
					instructions.add(new PDM.NAME(String.valueOf(label3), attrAST.attrLoc.get(ifStmt)));
					instructions.add(new PDM.UJMP(attrAST.attrLoc.get(ifStmt)));
					instructions.add(new PDM.LABEL(String.valueOf(label2), attrAST.attrLoc.get(ifStmt)));
					for (AST.Stmt elseStmt : elseStmts) {
						instructions.addAll(elseStmt.accept(this, arg));
					}
					instructions.add(new PDM.LABEL(String.valueOf(label3), attrAST.attrLoc.get(ifStmt)));
				}
				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.AssignStmt assignStmt, Mem.Frame arg) {
                ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
                instructions.addAll(assignStmt.srcExpr.accept(this, arg));
                instructions.addAll(assignStmt.dstExpr.accept(this, arg));
                return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.ExprStmt exprStmt, Mem.Frame arg) {
                ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
                instructions.addAll(exprStmt.expr.accept(this, arg));
                return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.CallExpr callExpr, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				AST.FunDef funDef = (AST.FunDef) attrAST.attrDef.get(callExpr);
				Mem.Frame okvir = attrAST.attrFrame.get(funDef);

				List<AST.Expr> allArgs = callExpr.args.getAll();
				for (int i = allArgs.size()-1; i >= 0; i--) {
					instructions.addAll(allArgs.get(i).accept(this, arg));
				}
				instructions.add(new PDM.REGN(PDM.REGN.Reg.FP, attrAST.attrLoc.get(callExpr)));
				if (Math.abs(attrAST.attrFrame.get(funDef).depth - arg.depth) == 0) {
					instructions.add(new PDM.LOAD(attrAST.attrLoc.get(callExpr)));
				}
				instructions.add(new PDM.NAME(callExpr.name, attrAST.attrLoc.get(callExpr)));
				instructions.add(new PDM.CALL(okvir, attrAST.attrLoc.get(callExpr)));

				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.VarExpr varExpr, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				AST.Def definicija = attrAST.attrDef.get(varExpr);
				if (definicija instanceof AST.VarDef) {
					Mem.Access dostop = attrAST.attrVarAccess.get(definicija);
					if (dostop instanceof Mem.RelAccess) {
                        int razadlja = Math.abs(arg.depth - ((Mem.RelAccess) dostop).depth);
                        instructions.add(new PDM.REGN(PDM.REGN.Reg.FP, attrAST.attrLoc.get(definicija)));
                        for (int i = 0; i < razadlja; i++) {
                            instructions.add(new PDM.LOAD(attrAST.attrLoc.get(definicija)));
                        }
                        instructions.add(new PDM.PUSH(((Mem.RelAccess) dostop).offset, attrAST.attrLoc.get(definicija)));
                        instructions.add(new PDM.OPER(PDM.OPER.Oper.ADD, attrAST.attrLoc.get(definicija)));
					} else {
						instructions.add(new PDM.NAME(varExpr.name, attrAST.attrLoc.get(definicija)));
					}
				} else if (definicija instanceof AST.ParDef) {
					Mem.RelAccess dostop = attrAST.attrParAccess.get(definicija);
					int razadlja = Math.abs(arg.depth - dostop.depth);
					instructions.add(new PDM.REGN(PDM.REGN.Reg.FP, attrAST.attrLoc.get(definicija)));
					for (int i = 0; i < razadlja; i++) {
						instructions.add(new PDM.LOAD(attrAST.attrLoc.get(definicija)));
					}
                    instructions.add(new PDM.PUSH(dostop.offset, attrAST.attrLoc.get(definicija)));
                    instructions.add(new PDM.OPER(PDM.OPER.Oper.ADD, attrAST.attrLoc.get(definicija)));
				} else {
                    Report.info("To sporočilo se ne sme prikazati");
                }
				if (attrAST.attrLVal.get(varExpr)) {
					instructions.add(new PDM.SAVE(attrAST.attrLoc.get(definicija)));
				} else {
					instructions.add(new PDM.LOAD(attrAST.attrLoc.get(definicija)));
				}
				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.BinExpr binExpr, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				instructions.addAll(binExpr.fstExpr.accept(this, arg));
				instructions.addAll(binExpr.sndExpr.accept(this, arg));
				PDM.OPER operation = new PDM.OPER(
				switch (binExpr.oper) {
					case OR -> PDM.OPER.Oper.OR;
					case AND -> PDM.OPER.Oper.AND;
					case EQU -> PDM.OPER.Oper.EQU;
					case NEQ -> PDM.OPER.Oper.NEQ;
					case GTH -> PDM.OPER.Oper.GTH;
					case LTH -> PDM.OPER.Oper.LTH;
					case GEQ -> PDM.OPER.Oper.GEQ;
					case LEQ -> PDM.OPER.Oper.LEQ;
					case ADD -> PDM.OPER.Oper.ADD;
					case SUB -> PDM.OPER.Oper.SUB;
					case MUL -> PDM.OPER.Oper.MUL;
					case DIV -> PDM.OPER.Oper.DIV;
					case MOD -> PDM.OPER.Oper.MOD;
				}, attrAST.attrLoc.get(binExpr));
				instructions.add(operation);
				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.UnExpr unExpr, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				instructions.addAll(unExpr.expr.accept(this, arg));
				if (unExpr.oper == AST.UnExpr.Oper.NOT) {
					instructions.add(new PDM.OPER(PDM.OPER.Oper.NOT, attrAST.attrLoc.get(unExpr)));
				} else if (unExpr.oper == AST.UnExpr.Oper.ADD) {
				} else if (unExpr.oper == AST.UnExpr.Oper.SUB) {
					instructions.add(new PDM.OPER(PDM.OPER.Oper.NEG, attrAST.attrLoc.get(unExpr)));
				} else if (unExpr.oper == AST.UnExpr.Oper.MEMADDR) {
					PDM.CodeInstr lastInstr = instructions.getLast();
					if (lastInstr instanceof PDM.LOAD) {
						instructions.removeLast();
					}
				} else {
					if (attrAST.attrLVal.get(unExpr) == null || !attrAST.attrLVal.get(unExpr)) {
						instructions.add(new PDM.LOAD(attrAST.attrLoc.get(unExpr)));
					} else {
						instructions.add(new PDM.SAVE(attrAST.attrLoc.get(unExpr)));
					}
				}
				return instructions;
			}

			@Override
			public List<PDM.CodeInstr> visit(AST.AtomExpr atomExpr, Mem.Frame arg) {
				ArrayList<PDM.CodeInstr> instructions = new ArrayList<>();
				PDM.CodeInstr instr;
				if (atomExpr.type == AST.AtomExpr.Type.INTCONST) {
					instr = new PDM.PUSH(Memory.decodeIntConst(atomExpr, attrAST.attrLoc.get(atomExpr)), attrAST.attrLoc.get(atomExpr));
					instructions.add(instr);
				} else if (atomExpr.type == AST.AtomExpr.Type.CHRCONST) {
					instr = new PDM.PUSH(Memory.decodeChrConst(atomExpr, attrAST.attrLoc.get(atomExpr)), attrAST.attrLoc.get(atomExpr));
					instructions.add(instr);
				} else {
					/* TODO add string compatability*/
					ArrayList<PDM.DataInstr> podatage = new ArrayList<>();
					podatage.add(new PDM.LABEL(atomExpr.value, attrAST.attrLoc.get(atomExpr)));
					Vector<Integer> stringDecoded = Memory.decodeStrConst(atomExpr, attrAST.attrLoc.get(atomExpr));
					for (int i = 0; i < stringDecoded.size(); i++) {
						podatage.add(new PDM.DATA(stringDecoded.get(i), attrAST.attrLoc.get(atomExpr)));
					}
					podatage.add(new PDM.DATA(0, attrAST.attrLoc.get(atomExpr)));
					attrAST.attrData.put(atomExpr, podatage);

					instructions.add(new PDM.NAME(atomExpr.value, attrAST.attrLoc.get(atomExpr)));
				}
				return instructions;
			}

			/* TODO */

		}

	}

	/**
	 * Generator seznama ukazov, ki predstavljajo kodo programa.
	 */
	public static class CodeSegmentGenerator {

		/**
		 * Abstraktno sintaksno drevo z dodanimi atributi izracuna pomnilniske
		 * predstavitve.
		 */
		private final AttrAST attrAST;

		/** Seznam ukazov za inicializacijo staticnih spremenljivk. */
		private final Vector<PDM.CodeInstr> codeInitSegment = new Vector<PDM.CodeInstr>();

		/** Seznam ukazov funkcij. */
		private final Vector<PDM.CodeInstr> codeFunsSegment = new Vector<PDM.CodeInstr>();

		/** Klicni zapis funkcije {@code main}. */
		private Mem.Frame main = null;

		/**
		 * Ustvari nov generator seznama ukazov, ki predstavljajo kodo programa.
		 *
		 * @param attrAST Abstraktno sintaksno drevo z dodanimi atributi izracuna
		 *                pomnilniske predstavitve.
		 */
		public CodeSegmentGenerator(final AttrAST attrAST) {
			this.attrAST = attrAST;
		}

		/**
		 * Izracuna seznam ukazov, ki predstavljajo kodo programa.
		 * 
		 * @return Seznam ukazov, ki predstavljajo kodo programa.
		 */
		public List<PDM.CodeInstr> codeSegment() {
			attrAST.ast.accept(new Generator(), null);
			codeInitSegment.addLast(new PDM.PUSH(0, null));
			codeInitSegment.addLast(new PDM.NAME("main", null));
			codeInitSegment.addLast(new PDM.CALL(main, null));
			codeInitSegment.addLast(new PDM.PUSH(0, null));
			codeInitSegment.addLast(new PDM.NAME("exit", null));
			codeInitSegment.addLast(new PDM.CALL(null, null));
			final Vector<PDM.CodeInstr> codeSegment = new Vector<PDM.CodeInstr>();
			codeSegment.addAll(codeInitSegment);
			codeSegment.addAll(codeFunsSegment);
			return Collections.unmodifiableList(codeSegment);
		}

		/**
		 * Obiskovalec, ki izracuna seznam ukazov, ki predstavljajo kodo programa.
		 */
		private class Generator implements AST.FullVisitor<Object, Object> {

			@SuppressWarnings({ "doclint:missing" })
			public Generator() {
			}

			@Override
			public Object visit(final AST.FunDef funDef, final Object arg) {
				if (funDef.stmts.size() == 0)
					return null;
				List<PDM.CodeInstr> code = attrAST.attrCode.get(funDef);
				codeFunsSegment.addAll(code);
				funDef.pars.accept(this, arg);
				funDef.stmts.accept(this, arg);
				switch (funDef.name) {
				case "main" -> main = attrAST.attrFrame.get(funDef);
				}
				return null;
			}

			@Override
			public Object visit(final AST.VarDef varDef, final Object arg) {
				switch (attrAST.attrVarAccess.get(varDef)) {
				case Mem.AbsAccess __: {
					List<PDM.CodeInstr> code = attrAST.attrCode.get(varDef);
					codeInitSegment.addAll(code);
					break;
				}
				case Mem.RelAccess __: {
					break;
				}
				default:
					throw new Report.InternalError();
				}
				return null;
			}

		}

	}

	/**
	 * Generator seznama ukazov, ki predstavljajo podatke programa.
	 */
	public static class DataSegmentGenerator {

		/**
		 * Abstraktno sintaksno drevo z dodanimi atributi izracuna pomnilniske
		 * predstavitve.
		 */
		private final AttrAST attrAST;

		/** Seznam ukazov, ki predstavljajo podatke programa. */
		private final Vector<PDM.DataInstr> dataSegment = new Vector<PDM.DataInstr>();

		/**
		 * Ustvari nov generator seznama ukazov, ki predstavljajo podatke programa.
		 *
		 * @param attrAST Abstraktno sintaksno drevo z dodanimi atributi izracuna
		 *                pomnilniske predstavitve.
		 */
		public DataSegmentGenerator(final AttrAST attrAST) {
			this.attrAST = attrAST;
		}

		/**
		 * Izracuna seznam ukazov, ki predstavljajo podatke programa.
		 * 
		 * @return Seznam ukazov, ki predstavljajo podatke programa.
		 */
		public List<PDM.DataInstr> dataSegment() {
			attrAST.ast.accept(new Generator(), null);
			return Collections.unmodifiableList(dataSegment);
		}

		/**
		 * Obiskovalec, ki izracuna seznam ukazov, ki predstavljajo podatke programa.
		 */
		private class Generator implements AST.FullVisitor<Object, Object> {

			@SuppressWarnings({ "doclint:missing" })
			public Generator() {
			}

			@Override
			public Object visit(final AST.VarDef varDef, final Object arg) {
				List<PDM.DataInstr> data = attrAST.attrData.get(varDef);
				if (data != null)
					dataSegment.addAll(data);
				varDef.inits.accept(this, arg);
				return null;
			}

			@Override
			public Object visit(final AST.AtomExpr atomExpr, final Object arg) {
				List<PDM.DataInstr> data = attrAST.attrData.get(atomExpr);
				if (data != null)
					dataSegment.addAll(data);
				return null;
			}

		}

	}

	// --- ZAGON ---

	/**
	 * Zagon izracuna pomnilniske predstavitve kot samostojnega programa.
	 * 
	 * @param cmdLineArgs Argumenti v ukazni vrstici.
	 */
	public static void main(final String[] cmdLineArgs) {
		System.out.println("This is PINS'25 compiler (code generation):");

		try {
			if (cmdLineArgs.length == 0)
				throw new Report.Error("No source file specified in the command line.");
			if (cmdLineArgs.length > 1)
				Report.warning("Unused arguments in the command line.");

			try (SynAn synAn = new SynAn(cmdLineArgs[0])) {
				// abstraktna sintaksa:
				final Abstr.AttrAST abstrAttrAST = Abstr.constructAST(synAn);
				// semanticna analiza:
				final SemAn.AttrAST semanAttrAST = SemAn.analyze(abstrAttrAST);
				// pomnilniska predstavitev:
				final Memory.AttrAST memoryAttrAST = Memory.organize(semanAttrAST);
				// generiranje kode:
				final CodeGen.AttrAST codegenAttrAST = CodeGen.generate(memoryAttrAST);

				(new AST.Logger(codegenAttrAST)).log();
				{
					int addr = 0;
					final List<PDM.CodeInstr> codeSegment = (new CodeSegmentGenerator(codegenAttrAST)).codeSegment();
					{
						System.out.println("\n\033[1mCODE SEGMENT:\033[0m");
						for (final PDM.CodeInstr instr : codeSegment) {
							System.out.printf("%8d [%s] %s\n", addr, instr.size(),
									(instr instanceof PDM.LABEL ? "" : "  ") + instr.toString());
							addr += instr.size();
						}
					}
					final List<PDM.DataInstr> dataSegment = (new DataSegmentGenerator(codegenAttrAST)).dataSegment();
					{
						System.out.println("\n\033[1mDATA SEGMENT:\033[0m");
						for (final PDM.DataInstr instr : dataSegment) {
							System.out.printf("%8d [%s] %s\n", addr, (instr instanceof PDM.SIZE) ? " " : instr.size(),
									(instr instanceof PDM.LABEL ? "" : "  ") + instr.toString());
							addr += instr.size();
						}
					}
					System.out.println();
				}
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