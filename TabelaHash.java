import java.util.NoSuchElementException;

/**
 * Tabela hash com endereçamento em separado (encadeamento): cada posição da tabela
 * referencia uma lista encadeada com as entradas cujas chaves foram mapeadas para ela.
 */
public class TabelaHash<K, V> implements IMapeamento<K, V> {

	private Lista<Entrada<K, V>>[] tabelaHash; /// tabela que referenciará todas as listas lineares encadeadas.
	                                           /// Nesse caso, estamos utilizando uma tabela hash com endereçamento em separado,
	                                           /// ou seja, os itens são armazenados em listas lineares encadeadas.

	private int capacidade; /// tamanho da tabela hash.
	                        /// deve ser um número primo grande para diminuirmos a probabilidade de colisões.

	// atributos de medição
	private long comparacoes;
	private long inicio;
	private long termino;

	// atributos do rehash
	/** Quando a quantidade de itens passa de 75% da capacidade, a tabela é redimensionada. */
	private static final double FATOR_CARGA_MAXIMO = 0.75;
	private boolean usarRehash; /// se false, a tabela nunca muda de tamanho (comportamento pedido no enunciado).
	private int quantidade;     /// quantidade de itens armazenados, usada para calcular o fator de carga.

	/**
	 * Construtor da classe que permite ligar o rehash: quando a tabela fica cheia demais,
	 * ela é recriada com o dobro do tamanho (arredondado para o próximo primo).
	 * @param capacidade quantidade inicial de posições da tabela hash.
	 * @param usarRehash true para redimensionar a tabela automaticamente.
	 */
	public TabelaHash(int capacidade, boolean usarRehash) {
		this(capacidade);
		this.usarRehash = usarRehash;
	}

	/**
	 * Construtor da classe.
	 * Esse método é responsável por inicializar a tabela hash que trabalha com endereçamento em separado.
	 * Assim, esse método atribui, ao atributo "capacidade", dessa classe, o valor passado por meio do parâmetro "capacidade".
	 * Esse método também cria um vetor, de tamanho "capacidade", de listas lineares; e o atribui ao atributo "tabelaHash".
	 * Adicionalmente, cada posição do vetor é inicializada com uma lista encadeada vazia.
	 * @param capacidade quantidade de posições da tabela hash. Cada posição é uma lista encadeada.
	 * @throws IllegalArgumentException caso a capacidade seja um número não positivo.
	 */
	@SuppressWarnings("unchecked")
	public TabelaHash(int capacidade) {

		if (capacidade < 1) {
			throw new IllegalArgumentException("A capacidade da tabela hash não pode ser menor do que 1.");
		}
		this.capacidade = capacidade;
		this.tabelaHash = (Lista<Entrada<K, V>>[]) new Lista[capacidade];
		for (int i = 0; i < capacidade; i++) {
			tabelaHash[i] = new Lista<>();
		}
	}

	/**
	 * Esse método implementa a função de transformação da tabela hash,
	 * ou seja, calcula a posição, na tabela hash, em que o item,
	 * que possui a chave informada por meio do parâmetro "chave", deve ser encontrado.
	 * A função de transformação utilizada corresponde ao resto da divisão do hashCode de "chave" pelo tamanho da tabela hash.
	 * @param chave chave da qual desejamos saber a posição na tabela hash.
	 * @return a posição, no intervalo [0, capacidade - 1], que o item deve ocupar na tabela hash.
	 */
	private int funcaoHash(K chave) {
		return Math.floorMod(chave.hashCode(), capacidade);
	}

	//#region Medição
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
	//#endregion

	/**
	 * Método responsável por inserir um novo item na tabela hash.
	 * Não é permitido inserir, nessa tabela hash, mais de um item com uma mesma chave.
	 * O item é inserido no final da lista encadeada associada à posição calculada pela função hash.
	 * @param chave chave do item que deve ser inserido na tabela hash.
	 * @param item referência ao item que deve ser inserido na tabela hash.
	 * @return a posição na tabela hash em que o novo item foi inserido.
	 * @throws IllegalArgumentException no caso de um item, com a mesma chave, já existir na tabela.
	 */
	@Override
	public int inserir(K chave, V item) {

		iniciarMedicao();
		if (usarRehash && quantidade + 1 > FATOR_CARGA_MAXIMO * capacidade) {
			rehash();
		}
		int posicao = funcaoHash(chave);
		Lista<Entrada<K, V>> lista = tabelaHash[posicao];
		try {
			if (contemChave(lista, chave)) {
				throw new IllegalArgumentException("Já existe um item com essa chave na tabela.");
			}
			lista.inserirFinal(new Entrada<>(chave, item));
			quantidade++;
			return posicao;
		} finally {
			comparacoes = lista.getComparacoes();
			finalizarMedicao();
		}
	}

	/** Retorna true se a lista já tiver uma entrada com a chave informada. */
	private boolean contemChave(Lista<Entrada<K, V>> lista, K chave) {
		try {
			lista.pesquisar(new Entrada<>(chave, null));
			return true;
		} catch (NoSuchElementException excecao) {
			return false;
		}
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
		Lista<Entrada<K, V>> lista = tabelaHash[funcaoHash(chave)];
		try {
			return lista.pesquisar(new Entrada<>(chave, null)).getValor();
		} finally {
			comparacoes = lista.getComparacoes();
			finalizarMedicao();
		}
	}

	/**
	 * Método responsável por remover, da tabela hash, o item
	 * cuja chave corresponde à que foi passada como parâmetro para esse método.
	 * @param chave chave do item que deve ser removido da tabela hash.
	 * @return uma referência ao item removido.
	 * @throws NoSuchElementException caso o item não seja localizado na tabela hash.
	 */
	@Override
	public V remover(K chave) {

		iniciarMedicao();
		Lista<Entrada<K, V>> lista = tabelaHash[funcaoHash(chave)];
		try {
			V item = lista.remover(new Entrada<>(chave, null)).getValor();
			quantidade--;
			return item;
		} finally {
			comparacoes = lista.getComparacoes();
			finalizarMedicao();
		}
	}

	//#region Rehash
	/**
	 * Rehash: cria uma tabela com o dobro do tamanho (próximo primo) e coloca cada entrada
	 * da tabela antiga na sua nova posição, recalculada pela função hash com a nova capacidade.
	 * As chaves já são todas diferentes, então não é preciso compará-las (não conta comparações).
	 */
	@SuppressWarnings("unchecked")
	private void rehash() {

		Lista<Entrada<K, V>>[] tabelaAntiga = tabelaHash;

		capacidade = proximoPrimo(2 * capacidade);
		tabelaHash = (Lista<Entrada<K, V>>[]) new Lista[capacidade];
		for (int i = 0; i < capacidade; i++) {
			tabelaHash[i] = new Lista<>();
		}

		for (Lista<Entrada<K, V>> lista : tabelaAntiga) {
			while (!lista.vazia()) {
				Entrada<K, V> entrada = lista.remover(0);
				tabelaHash[funcaoHash(entrada.getChave())].inserirFinal(entrada);
			}
		}
	}

	/** @return o menor número primo maior ou igual a numero. Usado pelo rehash de todas as tabelas. */
	static int proximoPrimo(int numero) {
		while (!ehPrimo(numero)) {
			numero++;
		}
		return numero;
	}

	private static boolean ehPrimo(int numero) {
		if (numero < 2) {
			return false;
		}
		for (int divisor = 2; divisor * divisor <= numero; divisor++) {
			if (numero % divisor == 0) {
				return false;
			}
		}
		return true;
	}

	/** @return a quantidade atual de posições da tabela (muda quando há rehash). */
	public int getCapacidade() {
		return capacidade;
	}
	//#endregion

	//#region Herança Object
	@Override
	public String toString() {
		return percorrer();
	}

	/**
	 * Método responsável por percorrer todo o conteúdo da tabela hash e retornar sua representação, em string.
	 * A string inclui o índice da tabela hash e seu correspondente conteúdo.
	 * Se a posição da tabela hash estiver vazia, é incluída uma mensagem explicativa.
	 * Caso contrário, para todos os itens, armazenados na lista encadeada
	 * associada a uma posição da tabela hash, são incluídos seus dados, sempre usando
	 * o polimorfismo do toString.
	 */
	@Override
	public String percorrer() {

		StringBuilder conteudo = new StringBuilder();
		conteudo.append("Tabela com ").append(capacidade).append(" posições e ").append(tamanho()).append(" itens\n");
		for (int i = 0; i < capacidade; i++) {
			conteudo.append("Posição[").append(i).append("]: ");
			if (tabelaHash[i].vazia())
				conteudo.append("vazia\n");
			else
				conteudo.append(tabelaHash[i]).append("\n");
		}
		return conteudo.toString();
	}

	/**
	 * Retorna o tamanho da tabela hash. O tamanho é a quantidade de itens efetivamente
	 * armazenados no momento, ou seja, pode ser um valor inclusive maior do que a sua
	 * capacidade inicial, dado o tratamento de colisões por lista encadeada.
	 * @return Inteiro, não negativo, com a quantidade de itens armazenados na tabela.
	 */
	@Override
	public int tamanho() {
		int tamanho = 0;
		for (Lista<Entrada<K, V>> lista : tabelaHash) {
			tamanho += lista.tamanho();
		}
		return tamanho;
	}
}
