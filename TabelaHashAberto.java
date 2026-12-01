import java.util.NoSuchElementException;

/**
 * Tabela hash com endereçamento aberto e rehashing linear (sondagem linear).
 * Remoções são lógicas: a entrada é marcada como removida e continua ocupando a posição,
 * para não interromper as sequências de sondagem de outras chaves.
 */
public class TabelaHashAberto<K, V> implements IMapeamento<K, V> {

	private Entrada<K, V>[] tabelaHash;

	private int capacidade; /// tamanho da tabela hash.
	                        /// deve ser um número primo grande para diminuirmos a probabilidade de colisões.

	// atributos de medição
	private long comparacoes;
	private long inicio;
	private long termino;

	// atributos do rehash
	/** Quando as posições ocupadas passam de 75% da capacidade, a tabela é redimensionada. */
	private static final double FATOR_CARGA_MAXIMO = 0.75;
	private boolean usarRehash; /// se false, a tabela nunca muda de tamanho (comportamento pedido no enunciado).
	private int ocupadas;       /// posições diferentes de null (itens + entradas removidas).

	/**
	 * Construtor da classe que permite ligar o rehash: quando a tabela fica cheia demais,
	 * ela é recriada com o dobro do tamanho (arredondado para o próximo primo).
	 * @param capacidade quantidade inicial de posições da tabela hash.
	 * @param usarRehash true para redimensionar a tabela automaticamente.
	 */
	public TabelaHashAberto(int capacidade, boolean usarRehash) {
		this(capacidade);
		this.usarRehash = usarRehash;
	}

	/**
	 * Construtor da classe.
	 * Esse método é responsável por inicializar a tabela hash que trabalha com endereçamento em aberto e rehashing.
	 * Assim, esse método atribui, ao atributo "capacidade", dessa classe, o valor passado por meio do parâmetro "capacidade".
	 * Esse método também cria um vetor, de tamanho "capacidade", de entradas; e o atribui ao atributo "tabelaHash".
	 * Adicionalmente, cada posição do vetor é inicializada com null.
	 * @param capacidade tamanho da tabela hash.
	 * @throws IllegalArgumentException caso a capacidade seja menor do que 1.
	 */
	@SuppressWarnings("unchecked")
	public TabelaHashAberto(int capacidade) {

		if (capacidade < 1) {
			throw new IllegalArgumentException("A capacidade da tabela hash não pode ser menor do que 1.");
		}
		this.capacidade = capacidade;
		this.tabelaHash = (Entrada<K, V>[]) new Entrada[capacidade];
		for (int i = 0; i < capacidade; i++) {
			tabelaHash[i] = null;
		}
	}

	/**
	 * Esse método implementa a função de transformação da tabela hash,
	 * ou seja, calcula a posição, na tabela hash, em que o item,
	 * que possui a chave informada por meio do parâmetro "chave", deve ser encontrado.
	 * A função de transformação utilizada corresponde ao resto da divisão do hashCode de "chave"
	 * pelo tamanho da tabela hash, deslocado de "tentativas" posições (sondagem linear).
	 * @param chave chave da qual desejamos saber a posição na tabela hash.
	 * @param tentativas quantidade de tentativas já realizadas com o objetivo de se localizar o item na tabela hash.
	 * @return a posição, no intervalo [0, capacidade - 1], a ser examinada nesta tentativa.
	 */
	private int funcaoHash(K chave, int tentativas) {
		return (Math.floorMod(chave.hashCode(), capacidade) + tentativas) % capacidade;
	}

	/** Zera a contagem de comparações e registra o início de uma operação. */
	private void iniciarMedicao() {
		comparacoes = 0;
		inicio = System.nanoTime();
	}

	/** Registra o término de uma operação. */
	private void finalizarMedicao() {
		termino = System.nanoTime();
	}

	@Override
	public long getComparacoes() {
		return comparacoes;
	}

	@Override
	public double getTempo() {
		return (termino - inicio) / 1_000_000.0;
	}

	/**
	 * Método responsável por inserir um novo item na tabela hash.
	 * Não é permitido inserir, nessa tabela hash, mais de um item com uma mesma chave.
	 * O item é armazenado na primeira posição livre (vazia ou com entrada removida) da sequência de sondagem,
	 * mas a sondagem continua até encontrar uma posição vazia, para garantir que a chave não existe mais adiante.
	 * @param chave chave do item que deve ser inserido na tabela hash.
	 * @param item referência ao item que deve ser inserido na tabela hash.
	 * @return a posição na tabela hash em que o novo item foi inserido.
	 * @throws IllegalArgumentException caso um item com a mesma chave já exista na tabela.
	 * @throws IllegalStateException caso a tabela esteja cheia.
	 */
	@Override
	public int inserir(K chave, V item) {

		iniciarMedicao();
		try {
			if (usarRehash && ocupadas + 1 > FATOR_CARGA_MAXIMO * capacidade) {
				rehash();
			}
			int posicaoLivre = -1;
			for (int tentativa = 0; tentativa < capacidade; tentativa++) {
				int posicao = funcaoHash(chave, tentativa);
				Entrada<K, V> entrada = tabelaHash[posicao];
				if (entrada == null) {
					// posição vazia: a chave não pode estar mais adiante na sequência
					if (posicaoLivre == -1) {
						posicaoLivre = posicao;
					}
					break;
				}
				if (entrada.isRemovida()) {
					// guarda a primeira posição livre, mas continua a sondagem
					if (posicaoLivre == -1) {
						posicaoLivre = posicao;
					}
				} else if (chavesIguais(chave, entrada)) {
					throw new IllegalArgumentException("Já existe um item com essa chave na tabela.");
				}
			}
			if (posicaoLivre == -1) {
				throw new IllegalStateException("A tabela hash está cheia.");
			}
			if (tabelaHash[posicaoLivre] == null) {
				ocupadas++; // reaproveitar uma entrada removida não ocupa uma posição nova
			}
			tabelaHash[posicaoLivre] = new Entrada<>(chave, item);
			return posicaoLivre;
		} finally {
			finalizarMedicao();
		}
	}

	/**
	 * Rehash: cria uma tabela com o dobro do tamanho (próximo primo) e coloca cada item
	 * na primeira posição vazia da sua nova sequência de sondagem. As entradas removidas
	 * são descartadas, o que também deixa as pesquisas mais curtas.
	 * As chaves já são todas diferentes, então não é preciso compará-las (não conta comparações).
	 */
	@SuppressWarnings("unchecked")
	private void rehash() {

		Entrada<K, V>[] tabelaAntiga = tabelaHash;

		capacidade = TabelaHash.proximoPrimo(2 * capacidade);
		tabelaHash = (Entrada<K, V>[]) new Entrada[capacidade];
		ocupadas = 0;

		for (Entrada<K, V> entrada : tabelaAntiga) {
			if (entrada != null && !entrada.isRemovida()) {
				int tentativa = 0;
				while (tabelaHash[funcaoHash(entrada.getChave(), tentativa)] != null) {
					tentativa++;
				}
				tabelaHash[funcaoHash(entrada.getChave(), tentativa)] = entrada;
				ocupadas++;
			}
		}
	}

	/** @return a quantidade atual de posições da tabela (muda quando há rehash). */
	public int getCapacidade() {
		return capacidade;
	}

	/** Compara a chave procurada com a chave de uma entrada armazenada, contabilizando uma comparação. */
	private boolean chavesIguais(K chave, Entrada<K, V> entrada) {
		comparacoes++;
		return chave.equals(entrada.getChave());
	}

	/**
	 * Localiza a posição da entrada não removida que contém a chave.
	 * @return a posição da entrada na tabela.
	 * @throws NoSuchElementException caso a chave não seja encontrada.
	 */
	private int localizar(K chave) {

		for (int tentativa = 0; tentativa < capacidade; tentativa++) {
			int posicao = funcaoHash(chave, tentativa);
			Entrada<K, V> entrada = tabelaHash[posicao];
			if (entrada == null) {
				break; // posição vazia: a chave não está na tabela
			}
			if (!entrada.isRemovida() && chavesIguais(chave, entrada)) {
				return posicao;
			}
		}
		throw new NoSuchElementException("O item não foi localizado na tabela hash.");
	}

	/**
	 * Método responsável por localizar, na tabela hash, o item
	 * cuja chave corresponde à que foi passada como parâmetro para esse método.
	 * @param chave chave do item que deve ser localizado na tabela hash.
	 * @return uma referência ao item encontrado.
	 * @throws NoSuchElementException caso o item não seja localizado na tabela hash.
	 */
	@Override
	public V pesquisar(K chave) {

		iniciarMedicao();
		try {
			return tabelaHash[localizar(chave)].getValor();
		} finally {
			finalizarMedicao();
		}
	}

	/**
	 * Método responsável por remover, da tabela hash, o item
	 * cuja chave corresponde à que foi passada como parâmetro para esse método.
	 * A remoção é lógica: a entrada é marcada como removida.
	 * @param chave chave do item que deve ser removido da tabela hash.
	 * @return uma referência ao item removido.
	 * @throws NoSuchElementException caso o item não seja localizado na tabela hash.
	 */
	@Override
	public V remover(K chave) {

		iniciarMedicao();
		try {
			Entrada<K, V> entrada = tabelaHash[localizar(chave)];
			entrada.setRemovida(true);
			return entrada.getValor();
		} finally {
			finalizarMedicao();
		}
	}

	//#region Herança Object
	@Override
	public String toString() {
		return percorrer();
	}
	//#endregion

	/**
	 * Método responsável por percorrer todo o conteúdo da tabela hash e retornar sua representação, em string.
	 * A string inclui o índice da tabela hash e seu correspondente conteúdo.
	 * Se a posição da tabela hash estiver vazia, é incluída uma mensagem explicativa.
	 * Caso contrário, para cada posição da tabela hash, são incluídos seus dados, sempre usando
	 * o polimorfismo do toString.
	 */
	@Override
	public String percorrer() {

		StringBuilder conteudo = new StringBuilder();
		for (int i = 0; i < capacidade; i++) {
			conteudo.append("Posição[").append(i).append("]: ");
			if ((tabelaHash[i] == null) || (tabelaHash[i].isRemovida())) {
				conteudo.append("vazia\n");
			} else {
				conteudo.append(tabelaHash[i]).append("\n");
			}
		}
		return conteudo.toString();
	}

	@Override
	public int tamanho() {
		int tamanho = 0;
		for (int i = 0; i < capacidade; i++) {
			if ((tabelaHash[i] != null) && !(tabelaHash[i].isRemovida())) {
				tamanho++;
			}
		}
		return tamanho;
	}
}
